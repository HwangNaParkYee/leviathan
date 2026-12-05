package com.example.leviathan.problem.controller.request;

public record SaveProblemRequest(
        String title,
        String question,
        String hint,
        int lv
) {
}
