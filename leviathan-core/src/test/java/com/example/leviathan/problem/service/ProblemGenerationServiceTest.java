package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;
import com.example.leviathan.problem.db.repository.ProblemRepository;
import com.example.leviathan.problem.domain.ProblemGeneration;
import com.example.leviathan.problem.event.ProblemGenerationRequestedEvent;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemGenerationServiceTest {

    private static final Duration TTL = Duration.ofHours(24);
    private static final ExecutionResponse CORRECT = new ExecutionResponse(3, "", "");
    private static final ExecutionResponse WRONG = new ExecutionResponse(1, "", "");
    private static final GeneratedProblemResponse GENERATED =
            new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", "touch a.txt");

    @Mock
    private ProblemRepository problemRepository;

    @Mock
    private ProblemExecutionService problemExecutionService;

    @Mock
    private ProblemEnvironmentService problemEnvironmentService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private InMemoryProblemGenerationStore store;
    private ProblemGenerationService problemGenerationService;
    private Member member;
    private Member other;

    @BeforeEach
    void setUp() {
        store = new InMemoryProblemGenerationStore();
        problemGenerationService = new ProblemGenerationService(
                problemRepository,
                store,
                problemExecutionService,
                problemEnvironmentService,
                new ProblemGenerationProperties(Duration.ofMinutes(5), TTL, Duration.ofMinutes(1)),
                eventPublisher);
        member = member(1L, Member.create("test@test.com", "testUser", "encrypted", "tester", null));
        other = member(2L, Member.create("other@test.com", "other", "encrypted", "other", null));
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    @DisplayName("요청하면 PENDING으로 보관하고 이벤트를 발행한다")
    void request_StoresAndPublishesEvent() {
        ProblemGeneration generation = problemGenerationService.request(member, "파일 이동", 2);

        assertTrue(store.find(generation.taskId()).orElseThrow().isPending());
        assertEquals(generation.taskId(), store.findTaskIdOf(1L).orElseThrow());
        verify(eventPublisher).publishEvent(new ProblemGenerationRequestedEvent(generation.taskId(), "파일 이동", 2));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("프롬프트가 비어 있으면 INVALID_PROMPT")
    void request_BlankPrompt(final String prompt) {
        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.request(member, prompt, 2));

        assertEquals(ProblemErrorCode.INVALID_PROMPT, e.getErrorCode());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("프롬프트가 500자를 넘으면 INVALID_PROMPT")
    void request_TooLongPrompt() {
        ProblemException e = assertThrows(ProblemException.class,
                () -> problemGenerationService.request(member, "a".repeat(501), 2));

        assertEquals(ProblemErrorCode.INVALID_PROMPT, e.getErrorCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -1})
    @DisplayName("난이도가 1~5가 아니면 INVALID_PROBLEM_LEVEL")
    void request_InvalidLevel(final int level) {
        ProblemException e = assertThrows(ProblemException.class,
                () -> problemGenerationService.request(member, "파일 이동", level));

        assertEquals(ProblemErrorCode.INVALID_PROBLEM_LEVEL, e.getErrorCode());
    }

    @Test
    @DisplayName("이미 생성 중인 요청이 있으면 PROBLEM_GENERATION_IN_PROGRESS")
    void request_AlreadyInProgress() {
        problemGenerationService.request(member, "기존 요청", 1);

        ProblemException e = assertThrows(ProblemException.class,
                () -> problemGenerationService.request(member, "파일 이동", 2));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_IN_PROGRESS, e.getErrorCode());
        verify(eventPublisher, times(1)).publishEvent(any(ProblemGenerationRequestedEvent.class));
    }

    @Test
    @DisplayName("제한 시간을 넘긴 요청은 TIMEOUT으로 실패 처리하고 새 요청을 받는다")
    void request_ExpiresStaleGeneration() {
        ProblemGeneration stale = stale(problemGenerationService.request(member, "기존 요청", 1));

        ProblemGeneration fresh = problemGenerationService.request(member, "파일 이동", 2);

        ProblemGeneration expired = store.find(stale.taskId()).orElseThrow();
        assertEquals(ProblemGenerationStatus.FAILED, expired.status());
        assertEquals(ProblemGenerationFailureType.TIMEOUT, expired.failureType());
        assertEquals(fresh.taskId(), store.findTaskIdOf(1L).orElseThrow());
    }

    @Test
    @DisplayName("확정하지 않은 초안이 있으면 버리고 새 요청을 받는다")
    void request_DiscardsPreviousDraft() {
        String previous = readyGeneration();

        ProblemGeneration fresh = problemGenerationService.request(member, "다른 문제", 2);

        assertTrue(store.find(previous).isEmpty());
        assertTrue(store.find(fresh.taskId()).orElseThrow().isPending());
        verify(problemEnvironmentService).discardDraft(previous);
        verify(problemExecutionService).discardDraft(previous);
    }

    @Test
    @DisplayName("다른 회원의 요청은 조회할 수 없다")
    void get_NotMine() {
        ProblemGeneration generation = problemGenerationService.request(member, "파일 이동", 2);

        ProblemException e = assertThrows(ProblemException.class,
                () -> problemGenerationService.get(generation.taskId(), other));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND, e.getErrorCode());
        assertEquals(generation.taskId(), problemGenerationService.get(generation.taskId(), member).taskId());
    }

    @Test
    @DisplayName("없는 요청을 조회하면 PROBLEM_GENERATION_NOT_FOUND")
    void get_Unknown() {
        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.get("unknown", member));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("결과가 오면 초안 파일과 이미지를 만들고 풀이를 검증한 뒤 READY가 된다")
    void complete_MakesDraftReady() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        stubJudge(taskId, WRONG, CORRECT);

        problemGenerationService.complete(taskId, GENERATED);

        ProblemGeneration ready = store.find(taskId).orElseThrow();
        assertTrue(ready.isReady());
        assertEquals("title", ready.title());
        assertEquals(4, ready.level());
        verify(problemEnvironmentService).saveDraft(taskId, GENERATED);
        verify(problemExecutionService).prepareDraft(taskId, "FROM ubuntu");
        verify(problemExecutionService).storeDraft(taskId);
        verify(problemExecutionService, never()).discardDraft(any());
        verifyNoInteractions(problemRepository);
    }

    @Test
    @DisplayName("검증을 통과한 초안 이미지를 보관하지 못하면 초안을 정리하고 READY가 되지 않는다")
    void complete_StoreFails() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        stubJudge(taskId, WRONG, CORRECT);
        doThrow(new ProblemException(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED))
                .when(problemExecutionService).storeDraft(taskId);

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.complete(taskId, GENERATED));

        assertEquals(ProblemErrorCode.PROBLEM_IMAGE_STORE_FAILED, e.getErrorCode());
        assertTrue(store.find(taskId).orElseThrow().isPending());
        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("풀기 전부터 정답 처리되는 문제는 검증 실패로 버린다")
    void complete_CorrectBeforeSolving() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        stubJudge(taskId, CORRECT, CORRECT);

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.complete(taskId, GENERATED));

        assertEquals(ProblemErrorCode.PROBLEM_SOLUTION_VERIFICATION_FAILED, e.getErrorCode());
        assertTrue(store.find(taskId).orElseThrow().isPending());
        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService).discardDraft(taskId);
        verify(problemExecutionService, never()).storeDraft(any());
    }

    @Test
    @DisplayName("모범 풀이로도 정답 처리되지 않는 문제는 검증 실패로 버린다")
    void complete_WrongAfterSolving() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        stubJudge(taskId, WRONG, WRONG);

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.complete(taskId, GENERATED));

        assertEquals(ProblemErrorCode.PROBLEM_SOLUTION_VERIFICATION_FAILED, e.getErrorCode());
        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("이미지 빌드에 실패하면 초안을 정리하고 예외를 그대로 던진다")
    void complete_BuildFails() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        doThrow(new IllegalStateException("docker build failed")).when(problemExecutionService).prepareDraft(taskId, "FROM ubuntu");

        assertThrows(IllegalStateException.class, () -> problemGenerationService.complete(taskId, GENERATED));

        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService, never()).judgeDraft(any(), any(), any());
    }

    @Test
    @DisplayName("이미 끝났거나 없는 요청의 결과가 와도 초안을 만들지 않는다")
    void complete_IgnoresFinishedGeneration() {
        String taskId = problemGenerationService.request(member, "파일 이동", 2).taskId();
        problemGenerationService.fail(taskId, ProblemGenerationFailureType.TIMEOUT);

        problemGenerationService.complete(taskId, GENERATED);
        problemGenerationService.complete("unknown", GENERATED);

        assertEquals(ProblemGenerationStatus.FAILED, store.find(taskId).orElseThrow().status());
        verifyNoInteractions(problemRepository, problemExecutionService, problemEnvironmentService);
    }

    @Test
    @DisplayName("초안을 만드는 동안 요청이 취소되면 만든 초안을 버린다")
    void complete_DiscardedWhileBuilding() {
        String taskId = problemGenerationService.request(member, "파일 이동", 2).taskId();
        when(problemExecutionService.judgeDraft(taskId, "", "exit 3")).thenReturn(WRONG);
        when(problemExecutionService.judgeDraft(taskId, "touch a.txt", "exit 3")).thenAnswer(invocation -> {
            problemGenerationService.discard(taskId, member);
            return CORRECT;
        });

        problemGenerationService.complete(taskId, GENERATED);

        assertTrue(store.find(taskId).isEmpty());
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("확정하면 문제를 저장하고 초안을 문제 경로와 이미지로 옮긴 뒤 COMPLETED가 된다")
    void confirm_PublishesProblem() {
        String taskId = readyGeneration();
        stubSave();

        Problem problem = problemGenerationService.confirm(taskId, member);
        completeTransaction(TransactionSynchronization.STATUS_COMMITTED);

        assertEquals(77L, problem.getId());
        assertEquals("title", problem.getTitle());
        assertEquals(4, problem.getLv());
        ProblemGeneration completed = store.find(taskId).orElseThrow();
        assertEquals(ProblemGenerationStatus.COMPLETED, completed.status());
        assertEquals(77L, completed.problemId());
        assertTrue(store.findTaskIdOf(1L).isEmpty());
        assertFalse(store.isLocked(taskId));
        verify(problemEnvironmentService).publishDraft(taskId, problem);
        verify(problemExecutionService).publishDraft(taskId, 77L);
        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("확정 트랜잭션이 커밋되기 전에는 초안을 지우지 않고 잠금을 유지한다")
    void confirm_BeforeCommit() {
        String taskId = readyGeneration();
        stubSave();

        problemGenerationService.confirm(taskId, member);

        assertTrue(store.isLocked(taskId));
        assertEquals(taskId, store.findTaskIdOf(1L).orElseThrow());
        verify(problemEnvironmentService, never()).discardDraft(any());
        verify(problemExecutionService, never()).discardDraft(any());
    }

    @Test
    @DisplayName("확정 트랜잭션이 롤백되면 옮긴 파일과 이미지를 지우고 초안은 READY로 되돌린다")
    void confirm_RolledBack() {
        String taskId = readyGeneration();
        stubSave();

        Problem problem = problemGenerationService.confirm(taskId, member);
        completeTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);

        assertTrue(store.find(taskId).orElseThrow().isReady());
        assertEquals(taskId, store.findTaskIdOf(1L).orElseThrow());
        assertFalse(store.isLocked(taskId));
        verify(problemEnvironmentService).discard(problem);
        verify(problemExecutionService).discard(77L);
        verify(problemEnvironmentService, never()).discardDraft(any());
        verify(problemExecutionService, never()).discardDraft(any());
    }

    @Test
    @DisplayName("확정 트랜잭션 결과를 알 수 없으면 파일과 초안을 지우지 않고 잠금만 푼다")
    void confirm_UnknownOutcome() {
        String taskId = readyGeneration();
        stubSave();

        problemGenerationService.confirm(taskId, member);
        completeTransaction(TransactionSynchronization.STATUS_UNKNOWN);

        assertFalse(store.isLocked(taskId));
        verify(problemEnvironmentService, never()).discard(any(Problem.class));
        verify(problemExecutionService, never()).discard(any());
        verify(problemEnvironmentService, never()).discardDraft(any());
    }

    @Test
    @DisplayName("초안이 준비되지 않은 요청은 확정할 수 없다")
    void confirm_NotReady() {
        String taskId = problemGenerationService.request(member, "파일 이동", 2).taskId();

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.confirm(taskId, member));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_READY, e.getErrorCode());
        verifyNoInteractions(problemRepository);
    }

    @Test
    @DisplayName("이미 확정한 요청은 다시 확정할 수 없다")
    void confirm_Twice() {
        String taskId = readyGeneration();
        stubSave();
        problemGenerationService.confirm(taskId, member);
        completeTransaction(TransactionSynchronization.STATUS_COMMITTED);

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.confirm(taskId, member));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_READY, e.getErrorCode());
        verify(problemRepository, times(1)).save(any());
    }

    @Test
    @DisplayName("확정 처리 중인 요청은 동시에 확정할 수 없다")
    void confirm_Locked() {
        String taskId = readyGeneration();
        store.lock(taskId, Duration.ofMinutes(1));

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.confirm(taskId, member));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_READY, e.getErrorCode());
        assertTrue(store.isLocked(taskId));
        verifyNoInteractions(problemRepository);
    }

    @Test
    @DisplayName("다른 회원의 초안은 관리자라도 확정할 수 없다")
    void confirm_NotMine() {
        String taskId = readyGeneration();

        ProblemException e = assertThrows(ProblemException.class, () -> problemGenerationService.confirm(taskId, other));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_NOT_FOUND, e.getErrorCode());
    }

    @Test
    @DisplayName("확정 중 이미지 등록에 실패하면 옮긴 파일을 정리하고 초안은 READY로 남긴다")
    void confirm_PublishFails() {
        String taskId = readyGeneration();
        stubSave();
        doThrow(new ProblemException(ProblemErrorCode.PROBLEM_EXECUTION_FAILED))
                .when(problemExecutionService).publishDraft(taskId, 77L);

        assertThrows(ProblemException.class, () -> problemGenerationService.confirm(taskId, member));

        assertTrue(store.find(taskId).orElseThrow().isReady());
        assertFalse(store.isLocked(taskId));
        verify(problemEnvironmentService).discard(any(Problem.class));
        verify(problemExecutionService).discard(77L);
        verify(problemExecutionService, never()).discardDraft(any());
    }

    @Test
    @DisplayName("초안을 버리면 보관 내용과 파일, 이미지를 지운다")
    void discard_Draft() {
        String taskId = readyGeneration();

        problemGenerationService.discard(taskId, member);

        assertTrue(store.find(taskId).isEmpty());
        assertTrue(store.findTaskIdOf(1L).isEmpty());
        verify(problemEnvironmentService).discardDraft(taskId);
        verify(problemExecutionService).discardDraft(taskId);
    }

    @Test
    @DisplayName("생성 중인 요청을 취소하면 다시 요청할 수 있다")
    void discard_Pending() {
        String taskId = problemGenerationService.request(member, "파일 이동", 2).taskId();

        problemGenerationService.discard(taskId, member);

        assertTrue(store.find(taskId).isEmpty());
        assertDoesNotThrow(() -> problemGenerationService.request(member, "다른 문제", 2));
        verify(problemExecutionService, never()).discardDraft(any());
    }

    @Test
    @DisplayName("실패 처리는 PENDING 요청에만 적용한다")
    void fail_OnlyPending() {
        String taskId = readyGeneration();

        problemGenerationService.fail(taskId, ProblemGenerationFailureType.AI_API_ERROR);

        assertTrue(store.find(taskId).orElseThrow().isReady());
    }

    @Test
    @DisplayName("보관 내용이 없거나 끝난 요청의 초안 이미지만 정리한다")
    void discardAbandonedDrafts() {
        String ready = readyGeneration();
        String pending = problemGenerationService.request(other, "파일 이동", 2).taskId();
        String failed = "failed-task";
        store.save(ProblemGeneration.create(failed, 3L, "p", 1).fail(ProblemGenerationFailureType.TIMEOUT), TTL);
        when(problemExecutionService.findDraftIds()).thenReturn(List.of(ready, pending, failed, "expired-task"));

        problemGenerationService.discardAbandonedDrafts();

        verify(problemExecutionService).discardDraft(failed);
        verify(problemExecutionService).discardDraft("expired-task");
        verify(problemExecutionService, never()).discardDraft(ready);
        verify(problemExecutionService, never()).discardDraft(pending);
    }

    @Test
    @DisplayName("이미지 없이 파일만 남은 초안도 보관 내용이 없으면 정리한다")
    void discardAbandonedDrafts_FilesOnly() {
        String ready = readyGeneration();
        when(problemExecutionService.findDraftIds()).thenReturn(List.of(ready, "expired-task"));
        when(problemEnvironmentService.findDraftIds()).thenReturn(List.of(ready, "expired-task", "files-only-task"));

        problemGenerationService.discardAbandonedDrafts();

        verify(problemEnvironmentService).discardDraft("files-only-task");
        verify(problemExecutionService).discardDraft("files-only-task");
        verify(problemExecutionService, times(1)).discardDraft("expired-task");
        verify(problemExecutionService, never()).discardDraft(ready);
    }

    private String readyGeneration() {
        String taskId = problemGenerationService.request(member, "파일 이동", 4).taskId();
        stubJudge(taskId, WRONG, CORRECT);
        problemGenerationService.complete(taskId, GENERATED);
        clearInvocations(problemExecutionService, problemEnvironmentService);
        return taskId;
    }

    private ProblemGeneration stale(final ProblemGeneration generation) {
        ProblemGeneration stale = new ProblemGeneration(
                generation.taskId(), generation.memberId(), generation.prompt(), generation.level(),
                generation.status(), null, null, null, null, null, Instant.now().minus(Duration.ofMinutes(10)));
        store.save(stale, TTL);
        return stale;
    }

    private void completeTransaction(final int status) {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.initSynchronization();
        synchronizations.forEach(synchronization -> synchronization.afterCompletion(status));
    }

    private void stubSave() {
        when(problemRepository.save(any())).thenAnswer(invocation -> {
            Problem problem = invocation.getArgument(0);
            ReflectionTestUtils.setField(problem, "id", 77L);
            return problem;
        });
    }

    private void stubJudge(final String taskId, final ExecutionResponse beforeSolving, final ExecutionResponse afterSolving) {
        lenient().when(problemExecutionService.judgeDraft(taskId, "", "exit 3")).thenReturn(beforeSolving);
        lenient().when(problemExecutionService.judgeDraft(taskId, "touch a.txt", "exit 3")).thenReturn(afterSolving);
    }

    private Member member(final Long id, final Member member) {
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
