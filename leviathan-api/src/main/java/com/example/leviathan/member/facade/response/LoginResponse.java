package com.example.leviathan.member.facade.response;

import com.example.leviathan.auth.service.jwt.AuthToken;

public record LoginResponse(
        String accessToken
) {

    public static LoginResponse from(final AuthToken authToken) {
        return new LoginResponse(authToken.accessToken());
    }
}
