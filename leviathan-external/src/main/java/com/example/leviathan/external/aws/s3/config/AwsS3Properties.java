package com.example.leviathan.external.aws.s3.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.s3")
public record AwsS3Properties(
        boolean enabled,
        String region,
        String bucket
) {
}
