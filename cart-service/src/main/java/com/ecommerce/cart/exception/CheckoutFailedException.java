package com.ecommerce.cart.exception;

import java.util.UUID;

public class CheckoutFailedException extends RuntimeException {

	public CheckoutFailedException(UUID userId, String reason) {
		super("Checkout failed for user " + userId + ": " + reason);
	}

	public CheckoutFailedException(String message) {
		super(message);
	}
}
