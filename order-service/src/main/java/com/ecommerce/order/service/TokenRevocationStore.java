package com.ecommerce.order.service;

public interface TokenRevocationStore {

	boolean isRevoked(String tokenId);
}
