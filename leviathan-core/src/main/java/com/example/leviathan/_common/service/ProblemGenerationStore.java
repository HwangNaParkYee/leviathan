package com.example.leviathan._common.service;

import com.example.leviathan.problem.domain.ProblemGeneration;

import java.time.Duration;
import java.util.Optional;

public interface ProblemGenerationStore {

    void save(final ProblemGeneration generation, final Duration ttl);

    Optional<ProblemGeneration> find(final String taskId);

    void delete(final String taskId);

    boolean occupy(final Long memberId, final String taskId, final Duration ttl);

    Optional<String> findTaskIdOf(final Long memberId);

    void release(final Long memberId, final String taskId);

    boolean lock(final String taskId, final Duration ttl);

    void unlock(final String taskId);
}
