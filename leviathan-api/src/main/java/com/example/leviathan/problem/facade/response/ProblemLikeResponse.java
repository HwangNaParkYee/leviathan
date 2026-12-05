package com.example.leviathan.problem.facade.response;

import com.example.leviathan.problem.db.entity.Problem;

public record ProblemLikeResponse(
        Long problemId
) {
    public static ProblemLikeResponse from(final Problem problem) {
        return new ProblemLikeResponse(problem.getId());
    }
}
