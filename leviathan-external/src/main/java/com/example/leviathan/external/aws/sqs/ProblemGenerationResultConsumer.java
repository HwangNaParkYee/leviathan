package com.example.leviathan.external.aws.sqs;

import com.example.leviathan.external.aws.sqs.config.AwsSqsProperties;
import com.example.leviathan.problem.service.ProblemGenerationResultHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "aws.sqs", name = "enabled", havingValue = "true")
public class ProblemGenerationResultConsumer implements SmartLifecycle {

    private static final int MAX_MESSAGES = 5;
    private static final int WAIT_TIME_SECONDS = 20;
    private static final long ERROR_BACKOFF_MILLIS = 5_000L;

    private final SqsClient sqsClient;
    private final AwsSqsProperties properties;
    private final ObjectMapper objectMapper;
    private final ProblemGenerationResultHandler resultHandler;

    private volatile boolean running;
    private Thread worker;

    @Override
    public void start() {
        running = true;
        worker = new Thread(this::pollLoop, "problem-generation-result-consumer");
        worker.setDaemon(true);
        worker.start();
    }

    @Override
    public void stop() {
        running = false;
        if (worker != null) {
            worker.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    private void pollLoop() {
        while (running) {
            try {
                receive().forEach(this::process);
            } catch (Exception e) {
                if (!running) {
                    return;
                }
                log.error("Failed to poll problem generation results", e);
                backoff();
            }
        }
    }

    private List<Message> receive() {
        return sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                .queueUrl(properties.resultQueueUrl())
                .maxNumberOfMessages(MAX_MESSAGES)
                .waitTimeSeconds(WAIT_TIME_SECONDS)
                .build()).messages();
    }

    private void process(final Message message) {
        ProblemGenerationResultMessage result = parse(message);
        if (result != null) {
            handle(result);
        }
        delete(message);
    }

    private ProblemGenerationResultMessage parse(final Message message) {
        try {
            ProblemGenerationResultMessage result = objectMapper.readValue(message.body(), ProblemGenerationResultMessage.class);
            if (result.taskId() == null) {
                log.warn("Problem generation result without taskId. messageId={}", message.messageId());
                return null;
            }
            return result;
        } catch (JsonProcessingException e) {
            log.warn("Unreadable problem generation result. messageId={}", message.messageId(), e);
            return null;
        }
    }

    private void handle(final ProblemGenerationResultMessage result) {
        if (result.isCompleted()) {
            resultHandler.handleCompleted(result.taskId(), result.toGeneratedProblem());
            return;
        }
        resultHandler.handleFailed(result.taskId(), result.errorType());
    }

    private void delete(final Message message) {
        sqsClient.deleteMessage(DeleteMessageRequest.builder()
                .queueUrl(properties.resultQueueUrl())
                .receiptHandle(message.receiptHandle())
                .build());
    }

    private void backoff() {
        try {
            Thread.sleep(ERROR_BACKOFF_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            running = false;
        }
    }
}
