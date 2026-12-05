package com.example.leviathan.common.advice;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.exception.BusinessException;
import com.example.leviathan.common.exception.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<LeviathanResponse<Void>> handleBusiness(final BusinessException e) {
        log.info("Business exception occurred: {}", e.getMessage());
        return ResponseEntity.status(ErrorCodeStatusResolver.resolve(e.getErrorCode())).body(LeviathanResponse.fail(e.getErrorCode()));
    }

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<LeviathanResponse<Void>> handleUnauthorized(final UnauthorizedException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(LeviathanResponse.fail("UNAUTHORIZED", e.getMessage()));
	}
}
