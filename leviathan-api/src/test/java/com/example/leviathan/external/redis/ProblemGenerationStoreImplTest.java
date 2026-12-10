package com.example.leviathan.external.redis;

import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.domain.ProblemGeneration;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ProblemGenerationStoreImplTest {

    private static final Duration TTL = Duration.ofHours(24);

    private InMemoryRedisStoreService redis;
    private ProblemGenerationStoreImpl store;

    @BeforeEach
    void setUp() {
        redis = new InMemoryRedisStoreService();
        store = new ProblemGenerationStoreImpl(redis, new ObjectMapper());
    }

    @Test
    @DisplayName("초안이 준비된 요청을 저장했다가 그대로 읽는다")
    void saveAndFind_Ready() {
        ProblemGeneration ready = ProblemGeneration.create("task-1", 7L, "파일 이동", 3).ready("제목", "본문\n둘째 줄", "힌트");

        store.save(ready, TTL);

        ProblemGeneration found = store.find("task-1").orElseThrow();
        assertEquals(ready.taskId(), found.taskId());
        assertEquals(ready.memberId(), found.memberId());
        assertEquals(ready.prompt(), found.prompt());
        assertEquals(ready.level(), found.level());
        assertEquals(ready.status(), found.status());
        assertEquals(ready.title(), found.title());
        assertEquals(ready.question(), found.question());
        assertEquals(ready.hint(), found.hint());
        assertEquals(ready.startedAt().toEpochMilli(), found.startedAt().toEpochMilli());
        assertNull(found.failureType());
        assertNull(found.problemId());
        assertEquals(TTL, redis.ttlOf("problem:generation:task-1"));
    }

    @Test
    @DisplayName("실패 사유와 확정된 문제 ID도 보존한다")
    void saveAndFind_FailedAndCompleted() {
        store.save(ProblemGeneration.create("failed", 7L, "p", 1).fail(ProblemGenerationFailureType.BUILD_FAILED), TTL);
        store.save(ProblemGeneration.create("done", 7L, "p", 1).ready("t", "q", null).complete(42L), TTL);

        assertEquals(ProblemGenerationFailureType.BUILD_FAILED, store.find("failed").orElseThrow().failureType());
        assertEquals(42L, store.find("done").orElseThrow().problemId());
        assertNull(store.find("done").orElseThrow().hint());
    }

    @Test
    @DisplayName("없는 요청은 빈 값이고 삭제하면 더 이상 읽히지 않는다")
    void findAndDelete() {
        store.save(ProblemGeneration.create("task-1", 7L, "p", 1), TTL);

        store.delete("task-1");

        assertTrue(store.find("task-1").isEmpty());
        assertTrue(store.find("unknown").isEmpty());
    }

    @Test
    @DisplayName("저장된 내용을 해석할 수 없으면 PROBLEM_GENERATION_STORE_FAILED 예외가 발생한다")
    void find_Corrupted() {
        redis.store("problem:generation:broken", "{not-json", TTL);

        ProblemException e = assertThrows(ProblemException.class, () -> store.find("broken"));

        assertEquals(ProblemErrorCode.PROBLEM_GENERATION_STORE_FAILED, e.getErrorCode());
    }

    @Test
    @DisplayName("회원당 하나의 요청만 점유할 수 있고 같은 요청으로만 해제된다")
    void occupyAndRelease() {
        assertTrue(store.occupy(7L, "task-1", TTL));
        assertFalse(store.occupy(7L, "task-2", TTL));
        assertEquals("task-1", store.findTaskIdOf(7L).orElseThrow());

        store.release(7L, "task-2");
        assertEquals("task-1", store.findTaskIdOf(7L).orElseThrow());

        store.release(7L, "task-1");
        assertTrue(store.findTaskIdOf(7L).isEmpty());
        assertTrue(store.occupy(7L, "task-2", TTL));
    }

    @Test
    @DisplayName("잠금은 한 번만 잡히고 풀면 다시 잡을 수 있다")
    void lockAndUnlock() {
        assertTrue(store.lock("task-1", Duration.ofMinutes(1)));
        assertFalse(store.lock("task-1", Duration.ofMinutes(1)));

        store.unlock("task-1");

        assertTrue(store.lock("task-1", Duration.ofMinutes(1)));
    }
}
