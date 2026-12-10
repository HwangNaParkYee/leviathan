package com.example.leviathan.external.aws.s3.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "aws.s3")
public record AwsS3Properties(
        String region,
        String bucket,
        @DefaultValue("10s") Duration apiCallTimeout,
        @DefaultValue("3s") Duration apiCallAttemptTimeout
) {
}
