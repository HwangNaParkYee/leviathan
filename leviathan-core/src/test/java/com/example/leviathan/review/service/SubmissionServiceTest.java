package com.example.leviathan.review.service;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan._common.service.ProblemExecutionService;
import com.example.leviathan.problem.service.ProblemVerificationService;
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
    private ProblemVerificationService problemVerificationService;

    @InjectMocks
    private SubmissionService submissionService;

    private final Problem problem = Problem.create(null, "title", "question", "hint", 1);
    private final Member member = Member.create("test@test.com", "testUser", "encrypted", "tester", null);

    @Test
    @DisplayName("채점 결과가 정답(exit code 3)이면 정답 제출 기록을 저장한다")
    void submit_Correct() {
        when(problemVerificationService.getScript(problem)).thenReturn("verify");
        when(problemExecutionService.judge(member.getId(), problem.getId(), "verify")).thenReturn(new ExecutionResponse(3, "", ""));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review review = submissionService.submit(member, problem, "touch a.txt");

        assertTrue(review.isCorrect());
        assertEquals("touch a.txt", review.getAnswer());
        assertEquals(member, review.getMemberId());
        assertEquals(problem, review.getProblemId());
    }

    @Test
    @DisplayName("채점 결과가 오답이면 오답 제출 기록을 저장한다")
    void submit_Wrong() {
        when(problemVerificationService.getScript(problem)).thenReturn("verify");
        when(problemExecutionService.judge(member.getId(), problem.getId(), "verify")).thenReturn(new ExecutionResponse(1, "", ""));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Review review = submissionService.submit(member, problem, "ls");

        assertFalse(review.isCorrect());
    }

    @Test
    @DisplayName("실행만 할 때는 제출 기록을 남기지 않는다")
    void run_NoReview() {
        when(problemExecutionService.run(member.getId(), problem.getId(), "ls")).thenReturn(new ExecutionResponse(0, "a.txt\n", ""));

        ExecutionResponse result = submissionService.run(member, problem, "ls");

        assertEquals("a.txt\n", result.output());
        verify(reviewRepository, never()).save(any());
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
