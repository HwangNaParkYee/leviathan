package com.example.leviathan.external.aws.sqs.exception;

import com.example.leviathan.common.exception.ExternalException;

public class SqsException extends ExternalException {

	public SqsException(final SqsErrorCode errorCode) {
		super(errorCode);
	}

	public SqsException(final SqsErrorCode errorCode, final Throwable e) {
		super(errorCode, e.getMessage());
	}
}
