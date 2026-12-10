package com.example.leviathan.problem.facade.response;

import com.example.leviathan.problem.db.entity.Problem;

public record ProblemGenerationConfirmResponse(
        Long problemId
) {

    public static ProblemGenerationConfirmResponse from(final Problem problem) {
        return new ProblemGenerationConfirmResponse(problem.getId());
    }
}
