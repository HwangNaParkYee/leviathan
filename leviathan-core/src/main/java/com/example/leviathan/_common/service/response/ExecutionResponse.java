package com.example.leviathan._common.service.response;

public record ExecutionResponse(int exitCode, String output, String errorOutput) {

    private static final int CORRECT_EXIT_CODE = 3;

    public boolean isCorrect() {
        return exitCode == CORRECT_EXIT_CODE;
    }

    public boolean isSuccess() {
        return exitCode == 0;
    }
}
