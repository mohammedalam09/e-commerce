package com.ecommerce.cart.exception;

public class CartNotFoundException extends RuntimeException {

	public CartNotFoundException(java.util.UUID userId) {
		super("Cart not found for user: " + userId);
	}
}
