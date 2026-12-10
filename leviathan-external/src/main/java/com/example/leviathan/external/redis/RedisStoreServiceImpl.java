package com.example.leviathan.external.redis;

import com.example.leviathan._common.service.RedisStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RedisStoreServiceImpl implements RedisStoreService {

	private final RedisTemplate<String, String> redisTemplate;

	@Override
	public void store(final String key, final String value, final Duration ttl) {
		redisTemplate.opsForValue().set(key, value, ttl);
	}

	@Override
	public String get(final String key) {
		return redisTemplate.opsForValue().get(key);
	}

	@Override
	public Boolean setIfAbsent(final String key, final String value, final Duration ttl) {
		return redisTemplate.opsForValue().setIfAbsent(key, value, ttl);
	}

	@Override
	public void delete(final String key) {
		redisTemplate.delete(key);
	}

	@Override
	public Long increment(final String key, final Duration ttl) {
		Long count = redisTemplate.opsForValue().increment(key);

		if(count == 1) {
			redisTemplate.expire(key, ttl);
		}
		return count;
	}

	@Override
	public void storeHash(final String key, final String field, final String value, final Duration ttl) {
		redisTemplate.opsForHash().put(key, field, value);
		redisTemplate.expire(key, ttl);
	}

	@Override
	public String getHashValue(final String key, final String field) {
		return (String) redisTemplate.opsForHash().get(key, field);
	}

	@Override
	public void deleteHash(final String key) {
		redisTemplate.delete(key);
	}
}
