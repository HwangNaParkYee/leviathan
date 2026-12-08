package com.example.leviathan.external.redis;

import com.example.leviathan._common.service.RedisStoreService;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRedisStoreService implements RedisStoreService {

    private final Map<String, String> values = new ConcurrentHashMap<>();
    private final Map<String, Duration> ttls = new ConcurrentHashMap<>();

    @Override
    public void store(final String key, final String value, final Duration ttl) {
        values.put(key, value);
        ttls.put(key, ttl);
    }

    @Override
    public String get(final String key) {
        return values.get(key);
    }

    @Override
    public Boolean setIfAbsent(final String key, final String value, final Duration ttl) {
        boolean stored = values.putIfAbsent(key, value) == null;
        if (stored) {
            ttls.put(key, ttl);
        }
        return stored;
    }

    @Override
    public void delete(final String key) {
        values.remove(key);
        ttls.remove(key);
    }

    @Override
    public Long increment(final String key, final Duration ttl) {
        return Long.valueOf(values.merge(key, "1", (current, one) -> String.valueOf(Long.parseLong(current) + 1)));
    }

    @Override
    public void storeHash(final String key, final String field, final String value, final Duration ttl) {
        values.put(key + "#" + field, value);
    }

    @Override
    public String getHashValue(final String key, final String field) {
        return values.get(key + "#" + field);
    }

    @Override
    public void deleteHash(final String key) {
        values.keySet().removeIf(stored -> stored.startsWith(key + "#"));
    }

    public Duration ttlOf(final String key) {
        return ttls.get(key);
    }
}
