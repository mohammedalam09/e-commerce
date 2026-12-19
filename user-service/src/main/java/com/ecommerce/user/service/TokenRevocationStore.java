package com.ecommerce.user.service;

import java.time.Duration;

public interface TokenRevocationStore {

	void revoke(String tokenId, Duration ttl);

	boolean isRevoked(String tokenId);
}
