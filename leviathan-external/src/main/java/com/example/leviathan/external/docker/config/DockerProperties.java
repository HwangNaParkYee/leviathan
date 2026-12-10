package com.example.leviathan.external.docker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "docker")
public record DockerProperties(
        @DefaultValue("docker_problems_file") String buildPath,
        @DefaultValue("30m") Duration sessionLifetime,
        @DefaultValue("60s") Duration judgeLifetime,
        @DefaultValue("10s") Duration execTimeout,
        @DefaultValue("15s") Duration processTimeout,
        @DefaultValue("256m") String memory,
        @DefaultValue("0.5") String cpus,
        @DefaultValue("64") int pidsLimit
) {
}
