package com.example.leviathan.auth.service;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.member.db.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String VALID_PASSWORD = "leviathan12!";

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("형식에 맞는 비밀번호와 새 아이디, 이메일이면 통과한다")
    void validateCondition_Success() {
        when(memberRepository.existsByMemberId("newUser")).thenReturn(false);
        when(memberRepository.existsByEmail("new@test.com")).thenReturn(false);

        assertDoesNotThrow(() -> authService.validateCondition(VALID_PASSWORD, "newUser", "new@test.com"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"1234", "short1!", "onlyletters", "12345678", "aaa12345!", "waytoolongpassword123!"})
    @DisplayName("형식에 맞지 않는 비밀번호는 INVALID_PASSWORD_FORMAT")
    void validateCondition_InvalidPassword(final String password) {
        AuthException e = assertThrows(AuthException.class,
                () -> authService.validateCondition(password, "newUser", "new@test.com"));

        assertEquals(AuthErrorCode.INVALID_PASSWORD_FORMAT, e.getErrorCode());
        verifyNoInteractions(memberRepository);
    }

    @Test
    @DisplayName("이미 사용 중인 아이디는 MEMBER_ALREADY_REGISTERED")
    void validateCondition_DuplicateMemberId() {
        when(memberRepository.existsByMemberId("taken")).thenReturn(true);

        AuthException e = assertThrows(AuthException.class,
                () -> authService.validateCondition(VALID_PASSWORD, "taken", "new@test.com"));

        assertEquals(AuthErrorCode.MEMBER_ALREADY_REGISTERED, e.getErrorCode());
    }

    @Test
    @DisplayName("이미 사용 중인 이메일은 MEMBER_ALREADY_REGISTERED")
    void validateCondition_DuplicateEmail() {
        when(memberRepository.existsByMemberId("newUser")).thenReturn(false);
        when(memberRepository.existsByEmail("taken@test.com")).thenReturn(true);

        AuthException e = assertThrows(AuthException.class,
                () -> authService.validateCondition(VALID_PASSWORD, "newUser", "taken@test.com"));

        assertEquals(AuthErrorCode.MEMBER_ALREADY_REGISTERED, e.getErrorCode());
    }

    @Test
    @DisplayName("이메일이 없으면 이메일 중복은 확인하지 않는다")
    void validateCondition_NullEmail() {
        when(memberRepository.existsByMemberId("newUser")).thenReturn(false);

        assertDoesNotThrow(() -> authService.validateCondition(VALID_PASSWORD, "newUser", null));
        verify(memberRepository, never()).existsByEmail(any());
    }
}
