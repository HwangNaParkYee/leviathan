package com.example.leviathan.auth.exception;

import com.example.leviathan.common.exception.BusinessException;
import com.example.leviathan.common.exception.ErrorCode;

public class AuthException extends BusinessException {
	public AuthException(final ErrorCode errorCode) {
		super(errorCode);
	}

	public AuthException(final ErrorCode errorCode, final Throwable cause) {
		super(errorCode, cause);
	}
}
