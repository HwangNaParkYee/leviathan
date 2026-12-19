package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProblemGenerationResultHandler {

    private final ProblemGenerationService problemGenerationService;

    public void handleCompleted(final String taskId, final GeneratedProblemResponse generated) {
        if (!isValid(generated)) {
            log.warn("Invalid problem generation result. taskId={}", taskId);
            problemGenerationService.fail(taskId, ProblemGenerationFailureType.INVALID_AI_RESPONSE);
            return;
        }

        try {
            problemGenerationService.complete(taskId, generated);
        } catch (Exception e) {
            log.error("Failed to complete problem generation. taskId={}", taskId, e);
            problemGenerationService.fail(taskId, failureTypeOf(e));
        }
    }

    public void handleFailed(final String taskId, final String errorType) {
        log.warn("Problem generation failed. taskId={}, errorType={}", taskId, errorType);
        problemGenerationService.fail(taskId, ProblemGenerationFailureType.from(errorType));
    }

    private ProblemGenerationFailureType failureTypeOf(final Exception e) {
        if (e instanceof ProblemException problemException
                && problemException.getErrorCode() == ProblemErrorCode.PROBLEM_SOLUTION_VERIFICATION_FAILED) {
            return ProblemGenerationFailureType.VERIFICATION_FAILED;
        }
        return ProblemGenerationFailureType.BUILD_FAILED;
    }

    private boolean isValid(final GeneratedProblemResponse generated) {
        return generated != null
                && hasText(generated.getTitle())
                && hasText(generated.getQuestion())
                && hasText(generated.getDockerfile())
                && hasText(generated.getVerifyScript())
                && hasText(generated.getSolutionScript());
    }

    private boolean hasText(final String value) {
        return value != null && !value.isBlank();
    }
}
