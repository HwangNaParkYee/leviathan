package com.example.leviathan.member.facade;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.service.AuthService;
import com.example.leviathan.auth.service.JwtTokenService;
import com.example.leviathan.auth.service.RefreshTokenStoreService;
import com.example.leviathan.auth.service.jwt.AuthToken;
import com.example.leviathan.member.controller.request.LoginRequest;
import com.example.leviathan.member.controller.request.SignUpRequest;
import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.exception.MemberErrorCode;
import com.example.leviathan.member.exception.MemberException;
import com.example.leviathan.member.service.MemberService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MemberFacadeTest {

    @Mock
    private AuthService authService;

    @Mock
    private MemberService memberService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private RefreshTokenStoreService refreshTokenStoreService;

    @InjectMocks
    private MemberFacade memberFacade;

    @Test
    @DisplayName("회원가입은 암호화한 비밀번호로 등록한다")
    void signUp_Success() {
        SignUpRequest dto = new SignUpRequest("test@test.com", "testUser", "password123", "tester", "school");
        when(passwordEncoder.encode("password123")).thenReturn("encrypted");

        memberFacade.signUp(dto);

        verify(authService).validateCondition("password123", "testUser", "test@test.com");
        verify(memberService).register("test@test.com", "testUser", "encrypted", "tester", "school");
    }

    @Test
    @DisplayName("가입 조건 검증에 실패하면 등록하지 않는다")
    void signUp_Fail_Validation() {
        SignUpRequest dto = new SignUpRequest("test@test.com", "testUser", "1234", "tester", "school");
        doThrow(new AuthException(AuthErrorCode.INVALID_PASSWORD_FORMAT))
                .when(authService).validateCondition("1234", "testUser", "test@test.com");

        AuthException e = assertThrows(AuthException.class, () -> memberFacade.signUp(dto));

        assertEquals(AuthErrorCode.INVALID_PASSWORD_FORMAT, e.getErrorCode());
        verify(memberService, never()).register(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("로그인에 성공하면 토큰을 발급하고 refreshToken을 저장한다")
    void login_Success() {
        Member member = memberWithId(1L);
        when(memberService.getMemberLoginId("user1")).thenReturn(member);
        when(passwordEncoder.matches("password123", "encrypted")).thenReturn(true);
        when(jwtTokenService.generateTokens(member.getMemberUuid())).thenReturn(AuthToken.from("access", "refresh"));

        AuthToken response = memberFacade.login(new LoginRequest("user1", "password123"));

        assertEquals("access", response.accessToken());
        assertEquals("refresh", response.refreshToken());
        verify(refreshTokenStoreService).store(member.getMemberUuid(), "refresh");
    }

    @Test
    @DisplayName("비밀번호가 틀리면 로그인 실패")
    void login_Fail_WrongPassword() {
        Member member = memberWithId(1L);
        when(memberService.getMemberLoginId("user1")).thenReturn(member);
        when(passwordEncoder.matches("wrong", "encrypted")).thenReturn(false);

        MemberException e = assertThrows(MemberException.class, () -> memberFacade.login(new LoginRequest("user1", "wrong")));

        assertEquals(MemberErrorCode.LOGIN_FAILED, e.getErrorCode());
        verify(refreshTokenStoreService, never()).store(any(), any());
    }

    @Test
    @DisplayName("없는 아이디도 LOGIN_FAILED로 응답한다")
    void login_Fail_UnknownId() {
        when(memberService.getMemberLoginId("nobody")).thenThrow(new MemberException(MemberErrorCode.MEMBER_NOT_FOUND));

        MemberException e = assertThrows(MemberException.class, () -> memberFacade.login(new LoginRequest("nobody", "password123")));

        assertEquals(MemberErrorCode.LOGIN_FAILED, e.getErrorCode());
    }

    @Test
    @DisplayName("탈퇴한 회원은 로그인할 수 없다")
    void login_Fail_Withdrawn() {
        Member member = memberWithId(1L);
        member.withDraw();
        when(memberService.getMemberLoginId("user1")).thenReturn(member);

        MemberException e = assertThrows(MemberException.class, () -> memberFacade.login(new LoginRequest("user1", "password123")));

        assertEquals(MemberErrorCode.LOGIN_FAILED, e.getErrorCode());
    }

    @Test
    @DisplayName("저장된 refreshToken과 일치하면 토큰을 재발급하고 교체한다")
    void reissue_Success() {
        Member member = memberWithId(1L);
        String uuid = member.getMemberUuid();
        when(jwtTokenService.parseMemberUuidFromRefreshToken("old")).thenReturn(uuid);
        when(refreshTokenStoreService.get(uuid)).thenReturn("old");
        when(jwtTokenService.isTokenEqual("old", "old")).thenReturn(true);
        when(memberService.getMemberUuid(uuid)).thenReturn(member);
        when(jwtTokenService.generateTokens(uuid)).thenReturn(AuthToken.from("newAccess", "newRefresh"));

        AuthToken response = memberFacade.reissue("old");

        assertEquals("newAccess", response.accessToken());
        verify(refreshTokenStoreService).store(uuid, "newRefresh");
    }

    @Test
    @DisplayName("저장된 refreshToken과 다르면 재발급하지 않고 저장된 토큰을 폐기한다")
    void reissue_Fail_Mismatch() {
        when(jwtTokenService.parseMemberUuidFromRefreshToken("stolen")).thenReturn("uuid");
        when(refreshTokenStoreService.get("uuid")).thenReturn("current");
        when(jwtTokenService.isTokenEqual("stolen", "current")).thenReturn(false);

        AuthException e = assertThrows(AuthException.class, () -> memberFacade.reissue("stolen"));

        assertEquals(AuthErrorCode.INVALID_TOKEN, e.getErrorCode());
        verify(refreshTokenStoreService).delete("uuid");
        verify(jwtTokenService, never()).generateTokens(any());
    }

    @Test
    @DisplayName("본인은 탈퇴할 수 있고 refreshToken이 폐기된다")
    void deleteMember_Self() {
        Member member = memberWithId(1L);
        when(memberService.getMemberId(1L)).thenReturn(member);

        memberFacade.deleteMember(1L, 1L);

        verify(memberService).withDraw(member);
        verify(refreshTokenStoreService).delete(member.getMemberUuid());
    }

    @Test
    @DisplayName("다른 회원을 탈퇴시킬 수 없다")
    void deleteMember_Other() {
        Member requester = memberWithId(1L);
        Member target = memberWithId(2L);
        when(memberService.getMemberId(1L)).thenReturn(requester);
        when(memberService.getMemberId(2L)).thenReturn(target);

        MemberException e = assertThrows(MemberException.class, () -> memberFacade.deleteMember(2L, 1L));

        assertEquals(MemberErrorCode.MEMBER_ACCESS_DENIED, e.getErrorCode());
        verify(memberService, never()).withDraw(any());
    }

    @Test
    @DisplayName("관리자는 다른 회원을 탈퇴시킬 수 있다")
    void deleteMember_Admin() {
        Member admin = Member.createAdmin("admin", "encrypted");
        ReflectionTestUtils.setField(admin, "id", 1L);
        Member target = memberWithId(2L);
        when(memberService.getMemberId(1L)).thenReturn(admin);
        when(memberService.getMemberId(2L)).thenReturn(target);

        memberFacade.deleteMember(2L, 1L);

        verify(memberService).withDraw(target);
    }

    private Member memberWithId(final Long id) {
        Member member = Member.create("user" + id + "@test.com", "user" + id, "encrypted", "user" + id, null);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
