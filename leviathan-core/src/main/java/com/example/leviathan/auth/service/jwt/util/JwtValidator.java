package com.example.leviathan.auth.service.jwt.util;

import com.example.leviathan.auth.exception.AuthErrorCode;
import com.example.leviathan.auth.exception.AuthException;
import com.example.leviathan.auth.service.jwt.type.TokenType;
import io.jsonwebtoken.Claims;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtValidator {

	private final JwtParser jwtParser;

	private static final String TOKEN_TYPE_CLAIM = "tokenType";

	public void validateToken(final String token, final TokenType tokenType) {
		try {
			Claims claims = jwtParser.parseClaims(token);
			validateClaims(claims, tokenType);
		} catch(Exception e) {
			throw new AuthException(AuthErrorCode.INVALID_TOKEN, e);
		}
	}

	private void validateClaims(final Claims claims, final TokenType tokenType) {
		String memberUuid = claims.getSubject();
		String parsedTokenType = claims.get(TOKEN_TYPE_CLAIM, String.class);

		if(!tokenType.getType().equals(parsedTokenType)) {
			throw new AuthException(AuthErrorCode.INVALID_TOKEN);
		}

		if(StringUtils.isBlank(memberUuid)) {
			throw new AuthException(AuthErrorCode.INVALID_TOKEN);
		}
	}
}
