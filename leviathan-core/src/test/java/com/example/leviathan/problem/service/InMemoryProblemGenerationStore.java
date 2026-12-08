package com.example.leviathan.problem.service;

import com.example.leviathan._common.service.ProblemGenerationStore;
import com.example.leviathan.problem.domain.ProblemGeneration;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

class InMemoryProblemGenerationStore implements ProblemGenerationStore {

    private final Map<String, ProblemGeneration> generations = new HashMap<>();
    private final Map<Long, String> members = new HashMap<>();
    private final Set<String> locks = new HashSet<>();

    @Override
    public void save(final ProblemGeneration generation, final Duration ttl) {
        generations.put(generation.taskId(), generation);
    }

    @Override
    public Optional<ProblemGeneration> find(final String taskId) {
        return Optional.ofNullable(generations.get(taskId));
    }

    @Override
    public void delete(final String taskId) {
        generations.remove(taskId);
    }

    @Override
    public boolean occupy(final Long memberId, final String taskId, final Duration ttl) {
        return members.putIfAbsent(memberId, taskId) == null;
    }

    @Override
    public Optional<String> findTaskIdOf(final Long memberId) {
        return Optional.ofNullable(members.get(memberId));
    }

    @Override
    public void release(final Long memberId, final String taskId) {
        members.remove(memberId, taskId);
    }

    @Override
    public boolean lock(final String taskId, final Duration ttl) {
        return locks.add(taskId);
    }

    @Override
    public void unlock(final String taskId) {
        locks.remove(taskId);
    }

    boolean isLocked(final String taskId) {
        return locks.contains(taskId);
    }
}
