package com.example.leviathan.auth.exception;

import com.example.leviathan.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {
	TOKEN_MISSING("A-401201", "토큰이 누락되었습니다."),
	INVALID_TOKEN("A-401202", "유효하지 않은 토큰입니다."),
	INVALID_PASSWORD_FORMAT("A-400203", "유효하지 않은 비밀번호입니다."),
	UNAUTHORIZED_MEMBER("A-401204", "인증되지 않은 사용자입니다."),
	FORBIDDEN_MEMBER("A-403205", "접근 권한이 없는 사용자입니다."),
	MEMBER_ALREADY_REGISTERED("A-409206", "이미 존재하는 유저입니다.");

	private final String code;
	private final String message;
}
