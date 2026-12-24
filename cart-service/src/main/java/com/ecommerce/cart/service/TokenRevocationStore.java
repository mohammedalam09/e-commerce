package com.ecommerce.cart.service;

public interface TokenRevocationStore {

	boolean isRevoked(String tokenId);
}
