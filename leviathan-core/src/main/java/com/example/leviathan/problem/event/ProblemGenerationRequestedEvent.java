package com.example.leviathan.problem.event;

public record ProblemGenerationRequestedEvent(
        String taskId,
        String prompt,
        int level
) {
}
