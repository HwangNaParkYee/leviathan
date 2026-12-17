package com.example.leviathan._common.service;

import com.example.leviathan._common.service.response.ExecutionResponse;

import java.util.List;

public interface ProblemExecutionService {

    void prepareDraft(final String taskId, final String dockerfile);

    ExecutionResponse judgeDraft(final String taskId, final String answer, final String verifyScript);

    void storeDraft(final String taskId);

    void publishDraft(final String taskId, final Long problemId);

    void discardDraft(final String taskId);

    List<String> findDraftIds();

    void start(final Long memberId, final Long problemId);

    ExecutionResponse run(final Long memberId, final Long problemId, final String command, final String typedCommand);

    ExecutionResponse judge(final Long memberId, final Long problemId, final String verifyScript);

    String findCommandHistory(final Long memberId);

    void stop(final Long memberId);

    void discard(final Long problemId);
}
