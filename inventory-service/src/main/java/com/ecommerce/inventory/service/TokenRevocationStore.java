package com.ecommerce.inventory.service;

public interface TokenRevocationStore {

	boolean isRevoked(String tokenId);
}
