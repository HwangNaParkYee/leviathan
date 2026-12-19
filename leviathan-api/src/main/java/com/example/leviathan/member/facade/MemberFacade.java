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
import com.example.leviathan.member.facade.response.MeResponse;
import com.example.leviathan.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberFacade {

    private final AuthService authService;
    private final MemberService memberService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenStoreService refreshTokenStoreService;

    @Transactional
    public void signUp(final SignUpRequest dto) {
        authService.validateCondition(dto.password(), dto.memberId(), dto.email());
        memberService.register(dto.email(), dto.memberId(), passwordEncoder.encode(dto.password()), dto.name(), dto.schoolName());
    }

    public AuthToken login(final LoginRequest dto) {
        Member member = findLoginMember(dto.memberId());

        if (member.getDeletedAt() != null || !passwordEncoder.matches(dto.password(), member.getPassword())) {
            throw new MemberException(MemberErrorCode.LOGIN_FAILED);
        }

        return issueTokens(member);
    }

    public AuthToken reissue(final String refreshToken) {
        String memberUuid = jwtTokenService.parseMemberUuidFromRefreshToken(refreshToken);

        if (!jwtTokenService.isTokenEqual(refreshToken, refreshTokenStoreService.get(memberUuid))) {
            refreshTokenStoreService.delete(memberUuid);
            throw new AuthException(AuthErrorCode.INVALID_TOKEN);
        }

        Member member = memberService.getMemberUuid(memberUuid);
        if (member.getDeletedAt() != null) {
            throw new AuthException(AuthErrorCode.INVALID_TOKEN);
        }

        return issueTokens(member);
    }

    public void logout(final Long memberId) {
        refreshTokenStoreService.delete(memberService.getMemberId(memberId).getMemberUuid());
    }

    @Transactional
    public void deleteMember(final Long targetMemberId, final Long memberId) {
        Member requester = memberService.getMemberId(memberId);
        Member target = memberService.getMemberId(targetMemberId);

        if (!requester.isAdmin() && !requester.isSameMember(target)) {
            throw new MemberException(MemberErrorCode.MEMBER_ACCESS_DENIED);
        }

        memberService.withDraw(target);
        refreshTokenStoreService.delete(target.getMemberUuid());
    }

    public MeResponse me(final Long memberId) {
        return new MeResponse(memberService.getMemberId(memberId).getMemberId());
    }

    private Member findLoginMember(final String loginId) {
        try {
            return memberService.getMemberLoginId(loginId);
        } catch (MemberException e) {
            throw new MemberException(MemberErrorCode.LOGIN_FAILED);
        }
    }

    private AuthToken issueTokens(final Member member) {
        AuthToken authToken = jwtTokenService.generateTokens(member.getMemberUuid());
        refreshTokenStoreService.store(member.getMemberUuid(), authToken.refreshToken());
        return authToken;
    }
}
