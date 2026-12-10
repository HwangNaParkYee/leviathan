package com.example.leviathan.auth.service;

import com.example.leviathan.auth.service.jwt.AuthToken;
import com.example.leviathan.auth.service.jwt.type.TokenType;
import com.example.leviathan.auth.service.jwt.util.JwtGenerator;
import com.example.leviathan.auth.service.jwt.util.JwtParser;
import com.example.leviathan.auth.service.jwt.util.JwtValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
public class JwtTokenService {

	private final JwtGenerator jwtGenerator;
	private final JwtParser jwtParser;
	private final JwtValidator jwtValidator;

	public AuthToken generateTokens(final String memberUuid) {
		String accessToken = jwtGenerator.generateToken(memberUuid, TokenType.ACCESS);
		String refreshToken = jwtGenerator.generateToken(memberUuid, TokenType.REFRESH);

		return AuthToken.from(accessToken, refreshToken);
	}

	public String parseMemberUuidFromAccessToken(final String accessToken) {
		String token = jwtParser.resolveToken(accessToken);
		jwtValidator.validateToken(token, TokenType.ACCESS);
		return jwtParser.parseClaims(token).getSubject();
	}

	public String parseMemberUuidFromRefreshToken(final String refreshToken) {
		jwtValidator.validateToken(refreshToken, TokenType.REFRESH);
		return jwtParser.parseClaims(refreshToken).getSubject();
	}

	public boolean isTokenEqual(final String requestToken, final String storedToken) {
		if(requestToken == null || storedToken == null) {
			return false;
		}

		return MessageDigest.isEqual(requestToken.getBytes(StandardCharsets.UTF_8),
				storedToken.getBytes(StandardCharsets.UTF_8));
	}
}
