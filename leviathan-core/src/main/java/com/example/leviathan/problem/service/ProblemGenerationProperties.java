package com.example.leviathan.problem.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "problem.generation")
public record ProblemGenerationProperties(
        @DefaultValue("5m") Duration timeout,
        @DefaultValue("24h") Duration draftTtl,
        @DefaultValue("1m") Duration confirmLockTtl
) {
}
