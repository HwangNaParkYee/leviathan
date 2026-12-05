package com.example.leviathan.problem.controller.request;

public record UpdateProblemRequest(
        Long problemId,
        String title,
        String question,
        String hint,
        int lv
) {
}
