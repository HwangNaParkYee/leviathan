package com.example.leviathan.problem;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.ProblemFileStorage;
import com.example.leviathan._common.service.RedisStoreService;
import com.example.leviathan._common.service.SqsService;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.external.redis.InMemoryRedisStoreService;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.db.repository.MemberRepository;
import com.example.leviathan.problem.controller.request.RunProblemRequest;
import com.example.leviathan.problem.controller.request.SubmitProblemRequest;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan.problem.facade.ProblemFacade;
import com.example.leviathan.review.facade.ReviewFacade;
import com.example.leviathan.review.facade.response.ReviewResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:submission;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false",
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
class SubmissionFlowTest {

    private static final String VERIFY_SCRIPT = "exit 3";
    private static final String HISTORY = "ls\ntouch a.txt";

    @TestConfiguration
    static class InMemoryConfig {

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
    private ProblemFacade problemFacade;

    @Autowired
    private ReviewFacade reviewFacade;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private ProblemFileStorage problemFileStorage;

    @Test
    @DisplayName("제출하면 명령어 기록은 저장소에 보관되고, 목록에는 없이 단건 조회에서만 본인에게 보인다")
    void submitStoresCommandHistoryOutsideDatabase() {
        Long memberId = saveMember();
        Long otherId = saveMember();
        Long problemId = saveProblem(memberId);
        when(problemExecutionService.judge(memberId, problemId, VERIFY_SCRIPT)).thenReturn(new ExecutionResponse(3, "", ""));
        when(problemExecutionService.findCommandHistory(memberId)).thenReturn(HISTORY);

        String result = problemFacade.submitProblem(memberId, new SubmitProblemRequest(problemId));

        List<ReviewResponse> reviews = reviewFacade.findByMemberIdReview(memberId);
        assertEquals("맞았습니다!!", result);
        assertEquals(1, reviews.size());
        assertEquals(1L, reviews.get(0).isRight());
        assertNull(reviews.get(0).answer());

        Long reviewId = reviews.get(0).id();
        ReviewResponse detail = reviewFacade.findByReviewId(reviewId, memberId);
        assertEquals(HISTORY, detail.answer());
        assertEquals(problemId, detail.problemId());
        assertNull(reviewFacade.findByReviewId(reviewId, otherId).answer());
        assertNull(reviewFacade.findByProblemIdReview(problemId).get(0).answer());
    }

    @Test
    @DisplayName("명령어 기록이 없어도 제출 기록은 저장된다")
    void submitWithoutCommandHistory() {
        Long memberId = saveMember();
        Long problemId = saveProblem(memberId);
        when(problemExecutionService.judge(memberId, problemId, VERIFY_SCRIPT)).thenReturn(new ExecutionResponse(1, "", ""));
        when(problemExecutionService.findCommandHistory(memberId)).thenReturn(null);

        String result = problemFacade.submitProblem(memberId, new SubmitProblemRequest(problemId));

        List<ReviewResponse> reviews = reviewFacade.findByMemberIdReview(memberId);
        assertEquals("틀렸습니다", result);
        assertEquals(1, reviews.size());
        assertNull(reviewFacade.findByReviewId(reviews.get(0).id(), memberId).answer());
    }

    @Test
    @DisplayName("실행할 명령어가 비어 있으면 거절한다")
    void runRejectsBlankCommand() {
        Long memberId = saveMember();
        Long problemId = saveProblem(memberId);

        ProblemException exception = assertThrows(ProblemException.class,
                () -> problemFacade.runProblem(memberId, new RunProblemRequest(problemId, " ", "ls")));

        assertEquals(ProblemErrorCode.INVALID_COMMAND, exception.getErrorCode());
    }

    private Long saveMember() {
        String id = UUID.randomUUID().toString().substring(0, 12);
        return memberRepository.save(Member.create(id + "@test.com", id, "encrypted", "tester", null)).getId();
    }

    private Long saveProblem(final Long memberId) {
        Member member = memberRepository.findById(memberId).orElseThrow();
        Problem problem = problemRepository.save(Problem.create(member, "title", "question", "hint", 1));
        problem.registerEnvironment();
        problemRepository.save(problem);
        problemFileStorage.save(problem.getStoragePath(), "verify.sh", VERIFY_SCRIPT);
        return problem.getId();
    }
}
