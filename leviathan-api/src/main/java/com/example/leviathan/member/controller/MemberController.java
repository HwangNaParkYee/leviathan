package com.example.leviathan.member.controller;

import com.example.leviathan.auth.security.handler.RefreshTokenCookieHandler;
import com.example.leviathan.auth.service.jwt.AuthToken;
import com.example.leviathan.common.LeviathanResponse;
import com.example.leviathan.common.annotation.LoginId;
import com.example.leviathan.member.controller.request.LoginRequest;
import com.example.leviathan.member.controller.request.SignUpRequest;
import com.example.leviathan.member.facade.MemberFacade;
import com.example.leviathan.member.facade.response.LoginResponse;
import com.example.leviathan.member.facade.response.MeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.example.leviathan.auth.security.handler.RefreshTokenCookieHandler.REFRESH_TOKEN_COOKIE_NAME;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class MemberController implements MemberApi {

    private final MemberFacade memberFacade;
    private final RefreshTokenCookieHandler cookieHandler;

    @Override
    @PostMapping("/signUp")
    public ResponseEntity<LeviathanResponse<Void>> signUp(@RequestBody final SignUpRequest dto) {
        memberFacade.signUp(dto);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @DeleteMapping("/deleteMember/{targetMemberId}")
    public ResponseEntity<LeviathanResponse<Void>> deleteMember(@PathVariable final Long targetMemberId, @LoginId final Long memberId) {
        memberFacade.deleteMember(targetMemberId, memberId);
        return ResponseEntity.ok().body(LeviathanResponse.success());
    }

    @Override
    @PostMapping("/login")
    public ResponseEntity<LeviathanResponse<LoginResponse>> login(@RequestBody final LoginRequest dto) {
        return tokenResponse(memberFacade.login(dto));
    }

    @Override
    @PostMapping("/reissue")
    public ResponseEntity<LeviathanResponse<LoginResponse>> reissue(@CookieValue(REFRESH_TOKEN_COOKIE_NAME) final String refreshToken) {
        return tokenResponse(memberFacade.reissue(refreshToken.strip()));
    }

    @Override
    @PostMapping("/logout")
    public ResponseEntity<LeviathanResponse<Void>> logout(@LoginId final Long memberId) {
        memberFacade.logout(memberId);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieHandler.createClearedRefreshTokenCookie().toString())
                .body(LeviathanResponse.success());
    }

    @Override
    @GetMapping("/me")
    public ResponseEntity<LeviathanResponse<MeResponse>> getCurrentUser(@LoginId final Long memberId) {
        return ResponseEntity.ok().body(LeviathanResponse.success(memberFacade.me(memberId)));
    }

    private ResponseEntity<LeviathanResponse<LoginResponse>> tokenResponse(final AuthToken authToken) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieHandler.createRefreshTokenCookie(authToken.refreshToken()).toString())
                .body(LeviathanResponse.success(LoginResponse.from(authToken)));
    }
}
