package com.ecommerce.cart.exception;

import java.util.UUID;

public class InvalidCartItemException extends RuntimeException {

	public InvalidCartItemException(UUID productId) {
		super("Invalid cart item for product: " + productId);
	}

	public InvalidCartItemException(String message) {
		super(message);
	}
}
