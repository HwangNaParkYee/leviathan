package com.example.leviathan.problem.config;

import com.example.leviathan.problem.service.ProblemGenerationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ProblemGenerationProperties.class)
public class ProblemGenerationConfig {
}
