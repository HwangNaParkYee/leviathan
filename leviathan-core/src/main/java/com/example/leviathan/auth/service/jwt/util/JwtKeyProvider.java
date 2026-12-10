package com.example.leviathan.auth.service.jwt.util;

import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Base64;

public class JwtKeyProvider {

	public static SecretKey getSigningKey(final String secretKey) {
		byte[] keyBytes = Base64.getDecoder().decode(secretKey);
		return Keys.hmacShaKeyFor(keyBytes);
	}
}

