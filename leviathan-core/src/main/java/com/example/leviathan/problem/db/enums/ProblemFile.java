package com.example.leviathan.problem.db.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProblemFile {
    DOCKERFILE("Dockerfile"),
    VERIFY_SCRIPT("verify.sh"),
    SOLUTION_SCRIPT("solution.sh");

    private final String fileName;
}
