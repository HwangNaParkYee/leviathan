package com.example.leviathan.external.docker.exception;

import com.example.leviathan.common.exception.ExternalException;

public class DockerException extends ExternalException {

	public DockerException(final DockerErrorCode errorCode) {
		super(errorCode);
	}

	public DockerException(final DockerErrorCode errorCode, final String target) {
		super(errorCode, String.format(errorCode.getMessage(), target));
	}
}
