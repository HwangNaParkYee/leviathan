package com.example.leviathan.external.aws.sqs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.sqs")
public record AwsSqsProperties(
        boolean enabled,
        String region,
        String requestQueueUrl,
        String resultQueueUrl
) {
}
