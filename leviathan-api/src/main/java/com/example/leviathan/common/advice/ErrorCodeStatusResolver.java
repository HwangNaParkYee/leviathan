package com.example.leviathan.common.advice;

import com.example.leviathan.common.exception.ErrorCode;
import org.springframework.http.HttpStatus;

public final class ErrorCodeStatusResolver {

    private static final int STATUS_LENGTH = 3;

    private ErrorCodeStatusResolver() {
    }

    public static HttpStatus resolve(final ErrorCode errorCode) {
        try {
            String code = errorCode.getCode();
            int start = code.indexOf('-') + 1;
            HttpStatus status = HttpStatus.resolve(Integer.parseInt(code.substring(start, start + STATUS_LENGTH)));
            return status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
        } catch (RuntimeException e) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}
