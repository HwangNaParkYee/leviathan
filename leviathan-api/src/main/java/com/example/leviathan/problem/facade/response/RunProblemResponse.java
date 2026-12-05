package com.example.leviathan.problem.facade.response;

import com.example.leviathan._common.service.response.ExecutionResponse;

public record RunProblemResponse(
        int exitCode,
        String output,
        String errorOutput
) {

    public static RunProblemResponse from(final ExecutionResponse result) {
        return new RunProblemResponse(result.exitCode(), result.output(), result.errorOutput());
    }
}
