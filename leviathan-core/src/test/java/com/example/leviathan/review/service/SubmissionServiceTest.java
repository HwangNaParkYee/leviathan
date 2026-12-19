package com.example.leviathan.review.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.example.leviathan.problem.service.ProblemEnvironmentService;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.db.repository.ReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock
    private ProblemExecutionService problemExecutionService;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProblemEnvironmentService problemEnvironmentService;

    @Mock
    private CommandHistoryService commandHistoryService;

    @InjectMocks
    private SubmissionService submissionService;

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", null);

    @Test
    @DisplayName("채점 결과가 정답(exit code 3)이면 명령어 기록 경로와 함께 정답 제출 기록을 저장한다")
    void submit_Correct() {
        when(problemEnvironmentService.getVerifyScript(problem)).thenReturn("verify");
        when(problemExecutionService.judge(member.getId(), problem.getId(), "verify")).thenReturn(new ExecutionResponse(3, "", ""));
        when(commandHistoryService.store(member)).thenReturn("submissions/abc/");
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review review = submissionService.submit(member, problem);

        assertTrue(review.isCorrect());
        assertEquals("submissions/abc/", review.getCommandHistoryPath());
        assertNull(review.getAnswer());
        assertEquals(member, review.getMemberId());
        assertEquals(problem, review.getProblemId());
    }

    @Test
    @DisplayName("채점 결과가 오답이면 오답 제출 기록을 저장하고, 명령어 기록이 없어도 저장한다")
    void submit_Wrong() {
        when(problemEnvironmentService.getVerifyScript(problem)).thenReturn("verify");
        when(problemExecutionService.judge(member.getId(), problem.getId(), "verify")).thenReturn(new ExecutionResponse(1, "", ""));
        when(commandHistoryService.store(member)).thenReturn(null);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review review = submissionService.submit(member, problem);

        assertFalse(review.isCorrect());
        assertFalse(review.hasCommandHistory());
    }

    @Test
    @DisplayName("풀이 세션이 없으면 명령어 기록과 제출 기록을 남기지 않는다")
    void submit_NoSession() {
        when(problemEnvironmentService.getVerifyScript(problem)).thenReturn("verify");
        when(problemExecutionService.judge(member.getId(), problem.getId(), "verify"))
                .thenThrow(new ProblemException(ProblemErrorCode.PROBLEM_SESSION_NOT_FOUND));

        assertThrows(ProblemException.class, () -> submissionService.submit(member, problem));

        verifyNoInteractions(commandHistoryService);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    @DisplayName("실행만 할 때는 제출 기록을 남기지 않는다")
    void run_NoReview() {
        when(problemExecutionService.run(member.getId(), problem.getId(), "cd /tmp\nls", "ls")).thenReturn(new ExecutionResponse(0, "a.txt\n", ""));

        ExecutionResponse result = submissionService.run(member, problem, "cd /tmp\nls", "ls");

        assertEquals("a.txt\n", result.output());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    @DisplayName("실행할 명령어가 비어 있으면 실행하지 않고 거절한다")
    void run_BlankCommand() {
        ProblemException blank = assertThrows(ProblemException.class, () -> submissionService.run(member, problem, " ", "ls"));
        ProblemException missing = assertThrows(ProblemException.class, () -> submissionService.run(member, problem, null, null));

        assertEquals(ProblemErrorCode.INVALID_COMMAND, blank.getErrorCode());
        assertEquals(ProblemErrorCode.INVALID_COMMAND, missing.getErrorCode());
        verifyNoInteractions(problemExecutionService);
    }

    @Test
    @DisplayName("세션 시작과 종료는 실행기에 위임한다")
    void startAndStop() {
        submissionService.start(member, problem);
        submissionService.stop(member);

        verify(problemExecutionService).start(member.getId(), problem.getId());
        verify(problemExecutionService).stop(member.getId());
    }
}
