package com.example.leviathan.external.aws.sqs;

import com.example.leviathan._common.service.response.GeneratedProblemResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProblemGenerationResultMessage(
        String taskId,
        String status,
        String title,
        String question,
        String hint,
        String dockerfile,
        String verifyScript,
        String solutionScript,
        String errorType,
        String errorMessage
) {
    private static final String COMPLETED = "COMPLETED";

    public boolean isCompleted() {
        return COMPLETED.equals(status);
    }

    public GeneratedProblemResponse toGeneratedProblem() {
        return new GeneratedProblemResponse(title, question, hint, 0, dockerfile, verifyScript, solutionScript);
    }
}
