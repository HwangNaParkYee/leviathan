package com.example.leviathan.external;

import com.example.leviathan.external.docker.config.DockerConfig;
import com.example.leviathan.external.docker.config.DockerProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DockerPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(DockerConfig.class);

    @Test
    @DisplayName("설정이 없으면 기본값을 쓴다")
    void defaults() {
        contextRunner.run(context -> {
            DockerProperties properties = context.getBean(DockerProperties.class);

            assertEquals("docker_problems_file", properties.buildPath());
            assertEquals(Duration.ofMinutes(30), properties.sessionLifetime());
            assertEquals(Duration.ofSeconds(60), properties.judgeLifetime());
            assertEquals(Duration.ofSeconds(10), properties.execTimeout());
            assertEquals(Duration.ofSeconds(15), properties.processTimeout());
            assertEquals("256m", properties.memory());
            assertEquals("0.5", properties.cpus());
            assertEquals(64, properties.pidsLimit());
        });
    }

    @Test
    @DisplayName("설정한 값으로 덮어쓴다")
    void overrides() {
        contextRunner
                .withPropertyValues("docker.session-lifetime=10m", "docker.memory=512m", "docker.pids-limit=128")
                .run(context -> {
                    DockerProperties properties = context.getBean(DockerProperties.class);

                    assertEquals(Duration.ofMinutes(10), properties.sessionLifetime());
                    assertEquals("512m", properties.memory());
                    assertEquals(128, properties.pidsLimit());
                    assertEquals(Duration.ofSeconds(10), properties.execTimeout());
                });
    }
}
