package com.example.leviathan.problem;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan._common.service.RedisStoreService;
import com.example.leviathan._common.service.SqsService;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.external.redis.InMemoryRedisStoreService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.db.repository.MemberRepository;
import com.example.leviathan.problem.controller.request.UserPromptRequest;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan.problem.facade.PromptFacade;
import com.example.leviathan.problem.facade.response.ProblemGenerationStatusResponse;
import com.example.leviathan.problem.service.ProblemGenerationResultHandler;
import com.example.leviathan.problem.service.ProblemEnvironmentService;
import com.example.leviathan.problem.service.ProblemService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:generation;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379",
        "security.jwt.token.secret-key=dGVzdC1vbmx5LXNlY3JldC1rZXktZm9yLWp3dC1zaWduaW5nLTMyYg==",
        "security.jwt.token.access-token-expiration=1800000",
        "security.jwt.token.refresh-token-expiration=1209600000",
        "aws.s3.region=ap-northeast-2",
        "aws.s3.bucket=leviathan-problems-test",
        "aws.ecr.region=ap-northeast-2",
        "aws.ecr.repository=leviathan-problems-test"
})
class ProblemGenerationFlowTest {

    private static final ExecutionResponse CORRECT = new ExecutionResponse(3, "", "");
    private static final ExecutionResponse WRONG = new ExecutionResponse(1, "", "");
    private static final GeneratedProblemResponse GENERATED =
            new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", "touch a.txt");

    @TestConfiguration
    static class InMemoryRedisConfig {

        @Bean
        @Primary
        RedisStoreService inMemoryRedisStoreService() {
            return new InMemoryRedisStoreService();
        }

        @Bean
        @Primary
        ProblemFileStorage inMemoryProblemFileStorage() {
            return new InMemoryProblemFileStorage();
        }
    }

    @MockitoBean
    private SqsService sqsService;

    @MockitoBean
    private ProblemExecutionService problemExecutionService;

    @Autowired
    private PromptFacade promptFacade;

    @Autowired
    private ProblemGenerationResultHandler resultHandler;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ProblemService problemService;

    @Autowired
    private ProblemEnvironmentService problemEnvironmentService;

    @Autowired
    private ProblemFileStorage problemFileStorage;

    @Autowired
    private ProblemRepository problemRepository;

    @Test
    @DisplayName("요청은 SQS로 전달되고, 결과가 오면 문제를 만들지 않고 초안만 READY로 보관한다")
    void requestThenReady() {
        Long memberId = saveMember();
        long problemsBefore = problemRepository.count();

        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId).taskId();

        verify(sqsService, timeout(3000)).sendMessage(any(), eq(taskId));
        assertEquals(ProblemGenerationStatus.PENDING, promptFacade.getProblemGeneration(taskId, memberId).status());
        stubJudge(WRONG, CORRECT);

        resultHandler.handleCompleted(taskId, GENERATED);

        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        assertEquals(ProblemGenerationStatus.READY, status.status());
        assertNull(status.problemId());
        assertEquals("title", status.draft().title());
        assertEquals("question", status.draft().question());
        assertEquals(3, status.draft().level());
        assertEquals(problemsBefore, problemRepository.count());
        assertEquals("FROM ubuntu", problemFileStorage.read("drafts/" + taskId + "/", "Dockerfile"));
        verify(problemExecutionService).prepareDraft(taskId, "FROM ubuntu");
    }

    @Test
    @DisplayName("초안을 확정하면 문제가 저장되고 파일이 문제 경로로 옮겨지며 COMPLETED가 된다")
    void confirm() {
        Long memberId = saveMember();
        String taskId = readyDraft(memberId);

        Long problemId = promptFacade.confirmProblemGeneration(taskId, memberId).problemId();

        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        assertEquals(ProblemGenerationStatus.COMPLETED, status.status());
        assertEquals(problemId, status.problemId());
        assertNull(status.draft());
        assertEquals(3, problemService.getProblem(problemId).getLv());
        assertEquals("title", problemService.getProblem(problemId).getTitle());
        assertEquals("exit 3", problemEnvironmentService.getVerifyScript(problemService.getProblem(problemId)));
        String storagePath = "problems/" + problemId + "/v1/";
        assertEquals("FROM ubuntu", problemFileStorage.read(storagePath, "Dockerfile"));
        assertEquals("touch a.txt", problemFileStorage.read(storagePath, "solution.sh"));
        assertThrows(ProblemException.class, () -> problemFileStorage.read("drafts/" + taskId + "/", "Dockerfile"));
        verify(problemExecutionService).publishDraft(taskId, problemId);
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("같은 초안을 두 번 확정할 수 없다")
    void confirmTwice() {
        Long memberId = saveMember();
        String taskId = readyDraft(memberId);
        promptFacade.confirmProblemGeneration(taskId, memberId);

        ProblemException e = assertThrows(ProblemException.class, () -> promptFacade.confirmProblemGeneration(taskId, memberId));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_READY, e.getErrorCode());
    }

    @Test
    @DisplayName("확정 중 이미지 등록에 실패하면 문제와 파일을 남기지 않고 초안은 그대로 둔다")
    void confirmFails() {
        Long memberId = saveMember();
        String taskId = readyDraft(memberId);
        long problemsBefore = problemRepository.count();
        doThrow(new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED))
                .when(problemExecutionService).publishDraft(eq(taskId), any());

        assertThrows(ProblemException.class, () -> promptFacade.confirmProblemGeneration(taskId, memberId));

        assertEquals(problemsBefore, problemRepository.count());
        assertEquals(ProblemGenerationStatus.READY, promptFacade.getProblemGeneration(taskId, memberId).status());
        assertEquals("FROM ubuntu", problemFileStorage.read("drafts/" + taskId + "/", "Dockerfile"));
        ArgumentCaptor<Long> problemId = ArgumentCaptor.forClass(Long.class);
        verify(problemExecutionService).discard(problemId.capture());
        assertThrows(ProblemException.class,
                () -> problemFileStorage.read("problems/" + problemId.getValue() + "/v1/", "verify.sh"));
    }

    @Test
    @DisplayName("초안을 버리면 보관 내용과 파일이 사라지고 문제는 만들어지지 않는다")
    void discard() {
        Long memberId = saveMember();
        String taskId = readyDraft(memberId);
        long problemsBefore = problemRepository.count();

        promptFacade.discardProblemGeneration(taskId, memberId);

        ProblemException e = assertThrows(ProblemException.class, () -> promptFacade.getProblemGeneration(taskId, memberId));
        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND, e.getErrorCode());
        assertEquals(problemsBefore, problemRepository.count());
        assertThrows(ProblemException.class, () -> problemFileStorage.read("drafts/" + taskId + "/", "Dockerfile"));
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("확정하지 않은 초안이 있어도 다시 요청하면 이전 초안을 버리고 새로 시작한다")
    void requestAgainDiscardsDraft() {
        Long memberId = saveMember();
        String previous = readyDraft(memberId);

        String fresh = promptFacade.requestProblemGeneration(new UserPromptRequest("다른 문제", 2), memberId).taskId();

        assertNotEquals(previous, fresh);
        assertEquals(ProblemGenerationStatus.PENDING, promptFacade.getProblemGeneration(fresh, memberId).status());
        assertThrows(ProblemException.class, () -> promptFacade.getProblemGeneration(previous, memberId));
        assertThrows(ProblemException.class, () -> problemFileStorage.read("drafts/" + previous + "/", "Dockerfile"));
    }

    @Test
    @DisplayName("생성 중에는 같은 회원이 또 요청할 수 없다")
    void requestWhilePending() {
        Long memberId = saveMember();
        promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId);

        ProblemException e = assertThrows(ProblemException.class,
                () -> promptFacade.requestProblemGeneration(new UserPromptRequest("다른 문제", 2), memberId));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_IN_PROGRESS, e.getErrorCode());
    }

    @Test
    @DisplayName("다른 회원의 초안은 조회하거나 확정하거나 버릴 수 없다")
    void notMine() {
        Long memberId = saveMember();
        Long otherId = saveMember();
        String taskId = readyDraft(memberId);

        assertThrows(ProblemException.class, () -> promptFacade.getProblemGeneration(taskId, otherId));
        assertThrows(ProblemException.class, () -> promptFacade.confirmProblemGeneration(taskId, otherId));
        assertThrows(ProblemException.class, () -> promptFacade.discardProblemGeneration(taskId, otherId));
        assertEquals(ProblemGenerationStatus.READY, promptFacade.getProblemGeneration(taskId, memberId).status());
    }

    @Test
    @DisplayName("모범 풀이로 정답 처리되지 않으면 초안을 남기지 않고 VERIFICATION_FAILED로 끝난다")
    void verificationFails() {
        Long memberId = saveMember();
        stubJudge(WRONG, WRONG);
        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId).taskId();

        resultHandler.handleCompleted(taskId, GENERATED);

        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        assertEquals(ProblemGenerationStatus.FAILED, status.status());
        assertEquals(ProblemGenerationFailureType.VERIFICATION_FAILED, status.failureType());
        assertNull(status.draft());
        verify(problemExecutionService).discardDraft(taskId);
        assertThrows(ProblemException.class, () -> problemFileStorage.read("drafts/" + taskId + "/", "verify.sh"));
    }

    @Test
    @DisplayName("SQS 전송에 실패하면 요청이 SEND_FAILED로 끝난다")
    void sendFails() {
        Long memberId = saveMember();
        doThrow(new IllegalStateException("sqs down")).when(sqsService).sendMessage(any(), any());

        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId).taskId();

        verify(sqsService, timeout(3000)).sendMessage(any(), eq(taskId));
        ProblemGenerationStatusResponse status = awaitFinished(taskId, memberId);
        assertEquals(ProblemGenerationStatus.FAILED, status.status());
        assertEquals(ProblemGenerationFailureType.SEND_FAILED, status.failureType());
    }

    @Test
    @DisplayName("이미지 빌드에 실패하면 초안을 남기지 않고 BUILD_FAILED로 끝난다")
    void buildFails() {
        Long memberId = saveMember();
        doThrow(new IllegalStateException("docker build failed")).when(problemExecutionService).prepareDraft(any(), any());
        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId).taskId();

        resultHandler.handleCompleted(taskId, GENERATED);

        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        assertEquals(ProblemGenerationStatus.FAILED, status.status());
        assertEquals(ProblemGenerationFailureType.BUILD_FAILED, status.failureType());
        assertThrows(ProblemException.class, () -> problemFileStorage.read("drafts/" + taskId + "/", "Dockerfile"));
    }

    @Test
    @DisplayName("Lambda가 실패를 알리면 그 유형으로 끝나고 바로 다시 요청할 수 있다")
    void lambdaReportsFailure() {
        Long memberId = saveMember();
        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("오늘 날씨", 1), memberId).taskId();

        resultHandler.handleFailed(taskId, "INVALID_PROMPT");

        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        assertEquals(ProblemGenerationStatus.FAILED, status.status());
        assertEquals(ProblemGenerationFailureType.INVALID_PROMPT, status.failureType());
        assertNotNull(status.failureMessage());
        assertDoesNotThrow(() -> promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 1), memberId));
    }

    private String readyDraft(final Long memberId) {
        stubJudge(WRONG, CORRECT);
        String taskId = promptFacade.requestProblemGeneration(new UserPromptRequest("파일 이동", 3), memberId).taskId();
        resultHandler.handleCompleted(taskId, GENERATED);
        assertEquals(ProblemGenerationStatus.READY, promptFacade.getProblemGeneration(taskId, memberId).status());
        return taskId;
    }

    private void stubJudge(final ExecutionResponse beforeSolving, final ExecutionResponse afterSolving) {
        when(problemExecutionService.judgeDraft(any(), eq(""), eq("exit 3"))).thenReturn(beforeSolving);
        when(problemExecutionService.judgeDraft(any(), eq("touch a.txt"), eq("exit 3"))).thenReturn(afterSolving);
    }

    private Long saveMember() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return memberRepository.save(Member.create(unique + "@test.com", unique, "encrypted", "tester", null)).getId();
    }

    private ProblemGenerationStatusResponse awaitFinished(final String taskId, final Long memberId) {
        long deadline = System.currentTimeMillis() + 3000;
        ProblemGenerationStatusResponse status = promptFacade.getProblemGeneration(taskId, memberId);
        while (status.status() == ProblemGenerationStatus.PENDING && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            status = promptFacade.getProblemGeneration(taskId, memberId);
        }
        return status;
    }
}
