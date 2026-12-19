package com.example.leviathan.problem.event;

import com.example.leviathan._common.config.AsyncConfig;
import com.example.leviathan._common.service.SqsService;
import com.example.leviathan.problem.db.enums.ProblemGenerationFailureType;
import com.example.leviathan.problem.service.ProblemGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProblemGenerationEventListener {

    private final ObjectProvider<SqsService> sqsService;
    private final ProblemGenerationService problemGenerationService;

    @Async(AsyncConfig.AI_TASK_EXECUTOR)
    @EventListener
    public void handleProblemGenerationRequested(final ProblemGenerationRequestedEvent event) {
        try {
            sqsService.getObject().sendMessage(ProblemGenerationMessage.from(event), event.taskId());
        } catch (Exception e) {
            log.error("Failed to send problem generation request. taskId={}", event.taskId(), e);
            problemGenerationService.fail(event.taskId(), ProblemGenerationFailureType.SEND_FAILED);
        }
    }

    private record ProblemGenerationMessage(String taskId, String prompt, int level) {

        private static ProblemGenerationMessage from(final ProblemGenerationRequestedEvent event) {
            return new ProblemGenerationMessage(event.taskId(), event.prompt(), event.level());
        }
    }
}
