package com.ecommerce.user.service;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RedisTokenRevocationStore implements TokenRevocationStore {

	private static final String KEY_PREFIX = "auth:revoked:";

	private final StringRedisTemplate redisTemplate;

	@Override
	public void revoke(String tokenId, Duration ttl) {
		if (!ttl.isNegative() && !ttl.isZero()) {
			redisTemplate.opsForValue().set(KEY_PREFIX + tokenId, "revoked", ttl);
		}
	}

	@Override
	public boolean isRevoked(String tokenId) {
		return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + tokenId));
	}
}
