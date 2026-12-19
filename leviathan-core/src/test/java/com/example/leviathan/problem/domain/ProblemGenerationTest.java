package com.example.leviathan.problem.domain;

import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProblemGenerationTest {

    private static final Duration TIMEOUT = Duration.ofMinutes(5);

    @Test
    @DisplayName("처음 만들면 PENDING이고 초안 내용이 없다")
    void create() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2);

        assertTrue(generation.isPending());
        assertTrue(generation.holdsDraft());
        assertNull(generation.title());
        assertNull(generation.problemId());
    }

    @Test
    @DisplayName("초안이 준비되면 READY가 되고 미리보기 내용을 가진다")
    void ready() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2).ready("title", "question", "hint");

        assertTrue(generation.isReady());
        assertTrue(generation.holdsDraft());
        assertEquals("title", generation.title());
        assertEquals(2, generation.level());
    }

    @Test
    @DisplayName("확정하면 COMPLETED가 되고 문제 ID를 가진다")
    void complete() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2)
                .ready("title", "question", "hint")
                .complete(77L);

        assertEquals(ProblemGenerationStatus.COMPLETED, generation.status());
        assertEquals(77L, generation.problemId());
        assertFalse(generation.holdsDraft());
    }

    @Test
    @DisplayName("실패하면 FAILED가 되고 사유를 가진다")
    void fail() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2).fail(ProblemGenerationFailureType.TIMEOUT);

        assertEquals(ProblemGenerationStatus.FAILED, generation.status());
        assertEquals(ProblemGenerationFailureType.TIMEOUT, generation.failureType());
        assertFalse(generation.holdsDraft());
    }

    @Test
    @DisplayName("PENDING인 채로 제한 시간을 넘겨야 만료다")
    void isExpired() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2);
        Instant later = generation.startedAt().plus(Duration.ofMinutes(6));

        assertFalse(generation.isExpired(TIMEOUT, generation.startedAt().plus(Duration.ofMinutes(4))));
        assertTrue(generation.isExpired(TIMEOUT, later));
        assertFalse(generation.ready("title", "question", "hint").isExpired(TIMEOUT, later));
    }

    @Test
    @DisplayName("요청한 회원만 본인 요청으로 본다")
    void isRequestedBy() {
        ProblemGeneration generation = ProblemGeneration.create("task", 1L, "파일 이동", 2);

        assertTrue(generation.isRequestedBy(1L));
        assertFalse(generation.isRequestedBy(2L));
        assertFalse(generation.isRequestedBy(null));
    }
}
