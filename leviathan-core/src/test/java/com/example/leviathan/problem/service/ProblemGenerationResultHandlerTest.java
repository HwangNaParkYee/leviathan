package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemGenerationResultHandlerTest {

    @Mock
    private ProblemGenerationService problemGenerationService;

    @InjectMocks
    private ProblemGenerationResultHandler resultHandler;

    @Test
    @DisplayName("정상 결과는 완료 처리한다")
    void handleCompleted() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", "touch a.txt");

        resultHandler.handleCompleted("task-10", generated);

        verify(problemGenerationService).complete("task-10", generated);
        verify(problemGenerationService, never()).fail(any(), any());
    }

    @Test
    @DisplayName("필수 항목이 빠진 결과는 INVALID_AI_RESPONSE로 실패 처리한다")
    void handleCompleted_MissingField() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 0, " ", "exit 3", "touch a.txt");

        resultHandler.handleCompleted("task-10", generated);

        verify(problemGenerationService).fail("task-10", ProblemGenerationFailureType.INVALID_AI_RESPONSE);
        verify(problemGenerationService, never()).complete(any(), any());
    }

    @Test
    @DisplayName("완료 처리 중 예외가 나면 BUILD_FAILED로 실패 처리한다")
    void handleCompleted_BuildFails() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", "touch a.txt");
        doThrow(new RuntimeException("docker build failed")).when(problemGenerationService).complete("task-10", generated);

        resultHandler.handleCompleted("task-10", generated);

        verify(problemGenerationService).fail("task-10", ProblemGenerationFailureType.BUILD_FAILED);
    }

    @Test
    @DisplayName("모범 풀이가 빠진 결과는 INVALID_AI_RESPONSE로 실패 처리한다")
    void handleCompleted_MissingSolution() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", null);

        resultHandler.handleCompleted("task-10", generated);

        verify(problemGenerationService).fail("task-10", ProblemGenerationFailureType.INVALID_AI_RESPONSE);
        verify(problemGenerationService, never()).complete(any(), any());
    }

    @Test
    @DisplayName("풀이 검증에 실패하면 VERIFICATION_FAILED로 실패 처리한다")
    void handleCompleted_VerificationFails() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 0, "FROM ubuntu", "exit 3", "touch a.txt");
        doThrow(new ProblemException(ProblemErrorCode.PROBLEM_SOLUTION_VERIFICATION_FAILED))
                .when(problemGenerationService).complete("task-10", generated);

        resultHandler.handleCompleted("task-10", generated);

        verify(problemGenerationService).fail("task-10", ProblemGenerationFailureType.VERIFICATION_FAILED);
    }

    @Test
    @DisplayName("실패 결과는 전달된 유형으로 실패 처리한다")
    void handleFailed() {
        resultHandler.handleFailed("task-10", "INVALID_PROMPT");
        resultHandler.handleFailed("task-11", "WHATEVER");

        verify(problemGenerationService).fail("task-10", ProblemGenerationFailureType.INVALID_PROMPT);
        verify(problemGenerationService).fail("task-11", ProblemGenerationFailureType.UNKNOWN_ERROR);
    }
}
