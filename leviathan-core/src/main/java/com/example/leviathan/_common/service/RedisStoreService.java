package com.example.leviathan._common.service;

import java.time.Duration;

public interface RedisStoreService {

	void store(final String key, final String value, final Duration ttl);

	String get(final String key);

	Boolean setIfAbsent(final String key, final String value, final Duration ttl);

	void delete(final String key);

	Long increment(final String key, final Duration ttl);

	void storeHash(final String key, final String field, final String value, final Duration ttl);

	String getHashValue(final String key, final String field);

	void deleteHash(final String key);
}
