package com.example.leviathan.common.advice;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.exception.BusinessException;
import com.example.leviathan.common.exception.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String FAIL_CODE_PREFIX = "FAIL-";
    private static final String UNEXPECTED_MESSAGE = "서버 내부 오류가 발생했습니다.";

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<LeviathanResponse<Void>> handleBusiness(final BusinessException e) {
        log.info("Business exception occurred: {}", e.getMessage());
        return ResponseEntity.status(ErrorCodeStatusResolver.resolve(e.getErrorCode())).body(LeviathanResponse.fail(e.getErrorCode()));
    }

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<LeviathanResponse<Void>> handleUnauthorized(final UnauthorizedException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(LeviathanResponse.fail("UNAUTHORIZED", e.getMessage()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<LeviathanResponse<Void>> handleException(final Exception e) {
		log.error("Unexpected exception occurred", e);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(LeviathanResponse.fail(FAIL_CODE_PREFIX + HttpStatus.INTERNAL_SERVER_ERROR.value(), UNEXPECTED_MESSAGE));
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(final Exception e, final Object body, final HttpHeaders headers,
															 final HttpStatusCode statusCode, final WebRequest request) {
		HttpStatus status = HttpStatus.valueOf(statusCode.value());
		String message = status.is5xxServerError() ? UNEXPECTED_MESSAGE : status.getReasonPhrase();

		return ResponseEntity.status(statusCode)
				.headers(headers)
				.body(LeviathanResponse.fail(FAIL_CODE_PREFIX + statusCode.value(), message));
	}
}
