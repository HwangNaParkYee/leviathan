package com.example.leviathan.problem.domain;

import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.db.enums.ProblemGenerationStatus;

import java.time.Duration;
import java.time.Instant;

public record ProblemGeneration(
        String taskId,
        Long memberId,
        String prompt,
        int level,
        ProblemGenerationStatus status,
        ProblemGenerationFailureType failureType,
        String title,
        String question,
        String hint,
        Long problemId,
        Instant startedAt
) {

    public static ProblemGeneration create(final String taskId, final Long memberId, final String prompt, final int level) {
        return new ProblemGeneration(taskId, memberId, prompt, level, ProblemGenerationStatus.PENDING,
                null, null, null, null, null, Instant.now());
    }

    public ProblemGeneration ready(final String title, final String question, final String hint) {
        return new ProblemGeneration(taskId, memberId, prompt, level, ProblemGenerationStatus.READY,
                null, title, question, hint, null, startedAt);
    }

    public ProblemGeneration complete(final Long problemId) {
        return new ProblemGeneration(taskId, memberId, prompt, level, ProblemGenerationStatus.COMPLETED,
                null, title, question, hint, problemId, startedAt);
    }

    public ProblemGeneration fail(final ProblemGenerationFailureType failureType) {
        return new ProblemGeneration(taskId, memberId, prompt, level, ProblemGenerationStatus.FAILED,
                failureType, null, null, null, null, startedAt);
    }

    public boolean isPending() {
        return status == ProblemGenerationStatus.PENDING;
    }

    public boolean isReady() {
        return status == ProblemGenerationStatus.READY;
    }

    public boolean holdsDraft() {
        return isPending() || isReady();
    }

    public boolean isExpired(final Duration timeout, final Instant now) {
        return isPending() && startedAt.plus(timeout).isBefore(now);
    }

    public boolean isRequestedBy(final Long memberId) {
        return this.memberId != null && this.memberId.equals(memberId);
    }
}
