package com.example.leviathan.external.aws.ecr.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "aws.ecr")
public record AwsEcrProperties(
        String region,
        String repository,
        @DefaultValue("5m") Duration transferTimeout,
        @DefaultValue("10s") Duration apiCallTimeout,
        @DefaultValue("3s") Duration apiCallAttemptTimeout
) {
}
