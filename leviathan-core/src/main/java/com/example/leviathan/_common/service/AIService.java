package com.example.leviathan._common.service;

import com.example.leviathan._common.service.response.GeneratedProblemResponse;

public interface AIService {

    boolean isValidTopic(final String topic);

    GeneratedProblemResponse generate(final String topic, final int level);
}
