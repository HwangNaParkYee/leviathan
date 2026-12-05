package com.example.leviathan.auth.service.jwt.util;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.service.jwt.setting.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

@Component
@RequiredArgsConstructor
public class JwtParser {

	private final JwtProperties jwtProperties;

	private static final String BEARER = "Bearer ";

	public Claims parseClaims(final String token) {
		try {
			return Jwts.parser()
					.verifyWith(getSigningKey())
					.build()
					.parseSignedClaims(token)
					.getPayload();
		} catch (Exception e) {
			throw new AuthException(AuthErrorCode.INVALID_TOKEN, e);
		}
	}

	public String resolveToken(final String token) {
		if(token != null && token.startsWith(BEARER)) {
			return token.substring(BEARER.length());
		}
		throw new AuthException(AuthErrorCode.INVALID_TOKEN);
	}

	private SecretKey getSigningKey() {                                      // Key → SecretKey
		return JwtKeyProvider.getSigningKey(jwtProperties.secretKey());
	}
}
