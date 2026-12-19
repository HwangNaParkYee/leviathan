package com.example.leviathan.problem.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProblemDraftCleaner {

    private final ProblemGenerationService problemGenerationService;

    @Scheduled(
            initialDelayString = "${problem.generation.cleanup-initial-delay:10m}",
            fixedDelayString = "${problem.generation.cleanup-interval:1h}")
    public void clean() {
        try {
            problemGenerationService.discardAbandonedDrafts();
        } catch (RuntimeException e) {
            log.warn("Failed to clean abandoned problem drafts", e);
        }
    }
}
