package com.example.leviathan.external.redis;

import com.example.leviathan._common.service.ProblemGenerationStore;
import com.example.leviathan._common.service.RedisStoreService;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;
import com.example.leviathan.problem.domain.ProblemGeneration;
import com.example.leviathan.problem.exception.ProblemErrorCode;
import com.example.leviathan.problem.exception.ProblemException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProblemGenerationStoreImpl implements ProblemGenerationStore {

    private static final String GENERATION_KEY_PREFIX = "problem:generation:";
    private static final String MEMBER_KEY_PREFIX = "problem:generation:member:";
    private static final String LOCK_KEY_PREFIX = "problem:generation:lock:";
    private static final String LOCKED = "1";

    private final RedisStoreService redisStoreService;
    private final ObjectMapper objectMapper;

    @Override
    public void save(final ProblemGeneration generation, final Duration ttl) {
        redisStoreService.store(generationKey(generation.taskId()), write(StoredGeneration.from(generation)), ttl);
    }

    @Override
    public Optional<ProblemGeneration> find(final String taskId) {
        return Optional.ofNullable(redisStoreService.get(generationKey(taskId)))
                .map(this::read)
                .map(StoredGeneration::toGeneration);
    }

    @Override
    public void delete(final String taskId) {
        redisStoreService.delete(generationKey(taskId));
    }

    @Override
    public boolean occupy(final Long memberId, final String taskId, final Duration ttl) {
        return Boolean.TRUE.equals(redisStoreService.setIfAbsent(memberKey(memberId), taskId, ttl));
    }

    @Override
    public Optional<String> findTaskIdOf(final Long memberId) {
        return Optional.ofNullable(redisStoreService.get(memberKey(memberId)));
    }

    @Override
    public void release(final Long memberId, final String taskId) {
        if (taskId.equals(redisStoreService.get(memberKey(memberId)))) {
            redisStoreService.delete(memberKey(memberId));
        }
    }

    @Override
    public boolean lock(final String taskId, final Duration ttl) {
        return Boolean.TRUE.equals(redisStoreService.setIfAbsent(lockKey(taskId), LOCKED, ttl));
    }

    @Override
    public void unlock(final String taskId) {
        redisStoreService.delete(lockKey(taskId));
    }

    private String write(final StoredGeneration stored) {
        try {
            return objectMapper.writeValueAsString(stored);
        } catch (JsonProcessingException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_STORE_FAILED, e);
        }
    }

    private StoredGeneration read(final String json) {
        try {
            return objectMapper.readValue(json, StoredGeneration.class);
        } catch (JsonProcessingException e) {
            throw new ProblemException(ProblemErrorCode.PROBLEM_GENERATION_STORE_FAILED, e);
        }
    }

    private String generationKey(final String taskId) {
        return GENERATION_KEY_PREFIX + taskId;
    }

    private String memberKey(final Long memberId) {
        return MEMBER_KEY_PREFIX + memberId;
    }

    private String lockKey(final String taskId) {
        return LOCK_KEY_PREFIX + taskId;
    }

    private record StoredGeneration(
            String taskId,
            Long memberId,
            String prompt,
            int level,
            String status,
            String failureType,
            String title,
            String question,
            String hint,
            Long problemId,
            long startedAt
    ) {

        private static StoredGeneration from(final ProblemGeneration generation) {
            return new StoredGeneration(
                    generation.taskId(),
                    generation.memberId(),
                    generation.prompt(),
                    generation.level(),
                    generation.status().name(),
                    generation.failureType() != null ? generation.failureType().name() : null,
                    generation.title(),
                    generation.question(),
                    generation.hint(),
                    generation.problemId(),
                    generation.startedAt().toEpochMilli());
        }

        private ProblemGeneration toGeneration() {
            return new ProblemGeneration(
                    taskId,
                    memberId,
                    prompt,
                    level,
                    ProblemGenerationStatus.valueOf(status),
                    failureType != null ? ProblemGenerationFailureType.valueOf(failureType) : null,
                    title,
                    question,
                    hint,
                    problemId,
                    Instant.ofEpochMilli(startedAt));
        }
    }
}
