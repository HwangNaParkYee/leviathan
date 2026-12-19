package com.example.leviathan.auth.security;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.security.authentication.MemberDetailReader;
import com.example.leviathan.auth.security.filter.JwtAuthenticationFilter;
import com.example.leviathan.auth.service.JwtTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private MemberDetailReader memberDetailReader;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/login", "/api/signUp", "/api/reissue", "/api/public/findByAllProblem",
            "/api/comments/article/3", "/api/reviews/problem/3", "/api/reviews/all", "/swagger-ui/index.html"})
    @DisplayName("화이트리스트 경로는 토큰 없이 통과한다")
    void whitelist_Passes(final String path) throws Exception {
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(new MockHttpServletRequest("GET", path), new MockHttpServletResponse(), chain);

        assertNotNull(chain.getRequest());
        verifyNoInteractions(jwtTokenService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/me", "/api/logout", "/api/reviews/problem_member/3", "/api/savePromptProblem"})
    @DisplayName("화이트리스트가 아닌 경로는 토큰이 없으면 TOKEN_MISSING")
    void protected_NoToken(final String path) {
        AuthException e = assertThrows(AuthException.class,
                () -> filter.doFilter(new MockHttpServletRequest("GET", path), new MockHttpServletResponse(), new MockFilterChain()));

        assertEquals(AuthErrorCode.TOKEN_MISSING, e.getErrorCode());
    }

    @Test
    @DisplayName("유효한 토큰이면 회원 PK를 principal로 인증 정보를 등록한다")
    void validToken_Authenticates() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/me");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token");
        when(jwtTokenService.parseMemberUuidFromAccessToken("Bearer token")).thenReturn("uuid");
        when(memberDetailReader.loadUserByUsername("uuid"))
                .thenReturn(new User("7", "unused", List.of(new SimpleGrantedAuthority("ROLE_MEMBER"))));

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertEquals(7L, authentication.getPrincipal());
        assertTrue(authentication.isAuthenticated());
    }
}
