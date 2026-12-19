package com.example.leviathan._common.service;

public interface SqsService {

    void sendMessage(final Object message, final String idempotencyKey);
}
