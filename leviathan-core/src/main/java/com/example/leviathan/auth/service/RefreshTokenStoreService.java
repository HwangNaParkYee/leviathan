package com.example.leviathan.auth.service;

import com.example.leviathan._common.service.RedisStoreService;
import com.example.leviathan.auth.service.jwt.setting.JwtProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RefreshTokenStoreService {

	private static final String KEY_PREFIX = "auth:refresh:";

	private final RedisStoreService redisStoreService;
	private final JwtProperties jwtProperties;

	public void store(final String memberUuid, final String refreshToken) {
		redisStoreService.store(key(memberUuid), refreshToken, Duration.ofMillis(jwtProperties.refreshTokenExpiration()));
	}

	public String get(final String memberUuid) {
		return redisStoreService.get(key(memberUuid));
	}

	public void delete(final String memberUuid) {
		redisStoreService.delete(key(memberUuid));
	}

	private String key(final String memberUuid) {
		return KEY_PREFIX + memberUuid;
	}
}
