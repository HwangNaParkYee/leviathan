package com.example.leviathan.external.aws.sqs.exception;

import com.example.leviathan.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SqsErrorCode implements ErrorCode {
	MESSAGE_SEND_FAIL("SQS-50001", "메시지 전송에 실패했습니다."),
	MESSAGE_SERIALIZATION_FAILED("SQS-50002", "메시지 직렬화에 실패했습니다."),
	MESSAGE_SIZE_EXCEEDED("SQS-40003", "메시지 크기가 제한을 초과했습니다.");

	private final String code;
	private final String message;
}
