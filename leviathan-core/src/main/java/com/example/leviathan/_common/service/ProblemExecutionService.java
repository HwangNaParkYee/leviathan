package com.example.leviathan._common.service;

import com.example.leviathan._common.service.response.ExecutionResponse;

public interface ProblemExecutionService {

    void prepare(final Long problemId, final String dockerfile);

    void start(final Long memberId, final Long problemId);

    ExecutionResponse run(final Long memberId, final Long problemId, final String command);

    ExecutionResponse judge(final Long memberId, final Long problemId, final String verifyScript);

    void stop(final Long memberId);
}
