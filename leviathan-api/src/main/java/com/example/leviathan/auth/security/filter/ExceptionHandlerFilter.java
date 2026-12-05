package com.example.leviathan.auth.security.filter;

import com.example.leviathan.auth.security.utils.SecurityResponseWriter;
import com.example.leviathan.common.exception.BusinessException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor
public class ExceptionHandlerFilter extends OncePerRequestFilter {

    private final SecurityResponseWriter securityResponseWriter;

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response, final FilterChain filterChain)
            throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } catch (BusinessException e) {
            securityResponseWriter.write(response, e.getErrorCode());
        } catch (Exception e) {
            log.error("Unexpected exception in security filter chain", e);
            securityResponseWriter.writeUnexpected(response);
        }
    }
}
