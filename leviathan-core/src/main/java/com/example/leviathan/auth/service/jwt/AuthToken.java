package com.example.leviathan.auth.service.jwt;

public record AuthToken(String accessToken, String refreshToken) {

	public static AuthToken from(final String accessToken, final String refreshToken) {
		return new AuthToken(accessToken, refreshToken);
	}
}
