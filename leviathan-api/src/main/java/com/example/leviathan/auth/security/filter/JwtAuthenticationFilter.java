package com.example.leviathan.auth.security.filter;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.security.authentication.MemberAuthentication;
import com.example.leviathan.auth.security.authentication.MemberDetailReader;
import com.example.leviathan.auth.security.config.SecurityWhitelist;
import com.example.leviathan.auth.service.JwtTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final String[] WHITELIST = SecurityWhitelist.getAllWhitelistPaths();

    private final JwtTokenService jwtTokenService;
    private final MemberDetailReader memberDetailReader;

    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String path = request.getRequestURI();
        return Arrays.stream(WHITELIST)
                .anyMatch(whitelist -> PATH_MATCHER.match(whitelist, path));
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request, final HttpServletResponse response, final FilterChain filterChain)
            throws ServletException, IOException {
        String memberUuid = getMemberUuidFromToken(request);
        doAuthentication(request, memberUuid);
        filterChain.doFilter(request, response);
    }

    private String getMemberUuidFromToken(final HttpServletRequest request) {
        String requestedToken = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (requestedToken == null || requestedToken.isBlank()) {
            throw new AuthException(AuthErrorCode.TOKEN_MISSING);
        }

        return jwtTokenService.parseMemberUuidFromAccessToken(requestedToken);
    }

    private void doAuthentication(final HttpServletRequest request, final String memberUuid) {
        UserDetails userDetails = memberDetailReader.loadUserByUsername(memberUuid);
        long memberId = Long.parseLong(userDetails.getUsername());

        MemberAuthentication authentication = MemberAuthentication.create(memberId, userDetails.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
