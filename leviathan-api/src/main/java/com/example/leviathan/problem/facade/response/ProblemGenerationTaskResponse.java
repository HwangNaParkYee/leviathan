package com.example.leviathan.problem.facade.response;

import com.example.leviathan.problem.domain.ProblemGeneration;

public record ProblemGenerationTaskResponse(
        String taskId
) {

    public static ProblemGenerationTaskResponse from(final ProblemGeneration generation) {
        return new ProblemGenerationTaskResponse(generation.taskId());
    }
}
