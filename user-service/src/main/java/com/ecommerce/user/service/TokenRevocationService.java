package com.ecommerce.user.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Service;

import org.springframework.security.oauth2.jwt.Jwt;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenRevocationService {

	private final TokenRevocationStore tokenRevocationStore;

	public void revoke(Jwt jwt) {
		String tokenId = jwt.getId();
		Instant expiresAt = jwt.getExpiresAt();
		if (tokenId == null || expiresAt == null) {
			throw new IllegalArgumentException("The authenticated token must have an ID and expiration");
		}
		tokenRevocationStore.revoke(tokenId, Duration.between(Instant.now(), expiresAt));
	}
}
