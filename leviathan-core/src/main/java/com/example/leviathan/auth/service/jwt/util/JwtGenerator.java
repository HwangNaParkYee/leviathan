package com.example.leviathan.auth.service.jwt.util;

import com.example.leviathan.auth.service.jwt.setting.JwtProperties;
import com.example.leviathan.auth.service.jwt.type.TokenType;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.sql.Date;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class JwtGenerator {

	private final JwtProperties jwtProperties;

	private static final String TOKEN_TYPE_CLAIM = "tokenType";

	public String generateToken(final String memberUuid, final TokenType tokenType) {
		Instant now = Instant.now();
		Instant expiration = generateExpiratoinInstant(tokenType, now);

		return Jwts.builder()
				.header().type("JWT").and()
				.subject(memberUuid)
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiration))
				.claim(TOKEN_TYPE_CLAIM, tokenType.getType())
				.signWith(getSigningKey(), SignatureAlgorithm.HS256)
				.compact();
	}

	private Instant generateExpiratoinInstant(final TokenType tokenType, final Instant now) {
		return now.plusMillis(calculateExpirationTime(tokenType));
	}

	private long calculateExpirationTime(final TokenType tokenType) {
		if(tokenType == TokenType.ACCESS) {
			return jwtProperties.accessTokenExpiration();
		}
		else return jwtProperties.refreshTokenExpiration();
	}

	private SecretKey getSigningKey() {
		return JwtKeyProvider.getSigningKey(jwtProperties.secretKey());
	}

}