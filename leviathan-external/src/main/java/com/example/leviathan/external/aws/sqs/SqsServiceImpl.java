package com.example.leviathan.external.aws.sqs;

import com.example.leviathan._common.service.SqsService;
import com.example.leviathan.external.aws.sqs.config.AwsSqsProperties;
import com.example.leviathan.external.aws.sqs.exception.SqsErrorCode;
import com.example.leviathan.external.aws.sqs.exception.SqsException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "aws.sqs", name = "enabled", havingValue = "true")
public class SqsServiceImpl implements SqsService {

    private static final int MAX_MESSAGE_BYTES = 256 * 1024;
    private static final String IDEMPOTENCY_KEY = "idempotencyKey";
    private static final String STRING_TYPE = "String";

    private final SqsClient sqsClient;
    private final AwsSqsProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    public void sendMessage(final Object message, final String idempotencyKey) {
        String body = serialize(message);

        try {
            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(properties.requestQueueUrl())
                    .messageBody(body)
                    .messageAttributes(Map.of(IDEMPOTENCY_KEY, MessageAttributeValue.builder()
                            .dataType(STRING_TYPE)
                            .stringValue(idempotencyKey)
                            .build()))
                    .build());
        } catch (SdkException e) {
            throw new SqsException(SqsErrorCode.MESSAGE_SEND_FAIL, e);
        } catch (Exception e) {
			throw new SqsException(SqsErrorCode.MESSAGE_SEND_FAIL, e);
		}
    }

    private String serialize(final Object message) {
        try {
            String body = objectMapper.writeValueAsString(message);
            if (body.getBytes(StandardCharsets.UTF_8).length > MAX_MESSAGE_BYTES) {
                throw new SqsException(SqsErrorCode.MESSAGE_SIZE_EXCEEDED);
            }
            return body;
        } catch (JsonProcessingException e) {
            throw new SqsException(SqsErrorCode.MESSAGE_SERIALIZATION_FAILED, e);
        }
    }
}
