package com.example.leviathan.problem.facade.response;

import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;
import com.example.leviathan.problem.domain.ProblemGeneration;

public record ProblemGenerationStatusResponse(
        String taskId,
        ProblemGenerationStatus status,
        Draft draft,
        Long problemId,
        ProblemGenerationFailureType failureType,
        String failureMessage
) {

    public static ProblemGenerationStatusResponse from(final ProblemGeneration generation) {
        ProblemGenerationFailureType failureType = generation.failureType();
        return new ProblemGenerationStatusResponse(
                generation.taskId(),
                generation.status(),
                generation.isReady() ? Draft.from(generation) : null,
                generation.problemId(),
                failureType,
                failureType != null ? failureType.getMessage() : null
        );
    }

    public record Draft(
            String title,
            String question,
            String hint,
            int level
    ) {

        private static Draft from(final ProblemGeneration generation) {
            return new Draft(generation.title(), generation.question(), generation.hint(), generation.level());
        }
    }
}
