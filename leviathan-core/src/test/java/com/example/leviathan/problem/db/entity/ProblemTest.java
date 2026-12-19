package com.example.leviathan.problem.db.entity;

import com.example.leviathan._common.service.response.ExecutionResponse;
import com.example.leviathan._common.service.response.GeneratedProblemResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProblemTest {

    @Test
    @DisplayName("문제를 수정하면 전달한 값으로 바뀐다")
    void update() {
        Problem problem = Problem.create(null, "title", "question", "hint", 1);

        problem.update("newTitle", "newQuestion", "newHint", 3);

        assertEquals("newTitle", problem.getTitle());
        assertEquals("newQuestion", problem.getContent());
        assertEquals("newHint", problem.getHint());
        assertEquals(3, problem.getLv());
    }

    @Test
    @DisplayName("AI 생성 결과로 문제를 만든다")
    void fromGenerated() {
        GeneratedProblemResponse generated = new GeneratedProblemResponse("title", "question", "hint", 2, "FROM ubuntu", "exit 3", "touch a.txt");

        Problem problem = Problem.fromGenerated(generated, null);

        assertEquals("title", problem.getTitle());
        assertEquals("question", problem.getContent());
        assertEquals("hint", problem.getHint());
        assertEquals(2, problem.getLv());
    }

    @Test
    @DisplayName("exit code 3이면 정답이다")
    void executionResult_Correct() {
        assertTrue(new ExecutionResponse(3, "", "").isCorrect());
        assertFalse(new ExecutionResponse(1, "", "").isCorrect());
        assertFalse(new ExecutionResponse(0, "", "").isCorrect());
    }

    @Test
    @DisplayName("exit code 0이면 실행 성공이다")
    void executionResult_Success() {
        assertTrue(new ExecutionResponse(0, "out", "").isSuccess());
        assertFalse(new ExecutionResponse(127, "", "not found").isSuccess());
    }
}
