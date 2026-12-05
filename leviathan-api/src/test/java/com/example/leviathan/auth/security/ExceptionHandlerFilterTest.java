package com.example.leviathan.auth.security;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.security.filter.ExceptionHandlerFilter;
import com.example.leviathan.auth.security.utils.SecurityResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionHandlerFilterTest {

    private final ExceptionHandlerFilter filter = new ExceptionHandlerFilter(new SecurityResponseWriter(new ObjectMapper()));

    @Test
    @DisplayName("BusinessException은 에러 코드의 상태와 본문으로 응답한다")
    void businessException() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            throw new AuthException(AuthErrorCode.INVALID_TOKEN);
        };

        filter.doFilter(new MockHttpServletRequest("GET", "/api/me"), response, chain);

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("A-401202"));
    }
}
