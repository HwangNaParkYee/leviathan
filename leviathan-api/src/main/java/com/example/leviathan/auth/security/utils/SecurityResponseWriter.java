package com.example.leviathan.auth.security.utils;

import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.advice.ErrorCodeStatusResolver;
import com.example.leviathan.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class SecurityResponseWriter {

    private final ObjectMapper objectMapper;

    public void write(final HttpServletResponse response, final ErrorCode errorCode) throws IOException {
        response.setStatus(ErrorCodeStatusResolver.resolve(errorCode).value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(LeviathanResponse.fail(errorCode)));
    }

	public void writeUnexpected(final HttpServletResponse response) throws IOException {
		response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write(objectMapper.writeValueAsString(
				LeviathanResponse.fail("FAIL-500", "서버 내부 오류가 발생했습니다.")));
	}
}
