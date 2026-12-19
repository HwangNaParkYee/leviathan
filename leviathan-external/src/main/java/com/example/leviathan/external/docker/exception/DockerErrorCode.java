package com.example.leviathan.external.docker.exception;

import com.example.leviathan.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DockerErrorCode implements ErrorCode {
	DOCKER_TIMEOUT("DOCKER-40001", "명령어 요청 중 타임아웃이 발생했습니다.");

	private final String code;
	private final String message;
}
