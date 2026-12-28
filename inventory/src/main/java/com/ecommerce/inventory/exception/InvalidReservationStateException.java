package com.ecommerce.inventory.exception;

import java.util.UUID;

public class InvalidReservationStateException extends RuntimeException {

	public InvalidReservationStateException(Long orderId) {
		super("Stock reservations for order " + orderId + " are not all in the required state");
	}

	public InvalidReservationStateException(UUID orderId) {
		super("Stock reservations for order " + orderId + " are not all in the required state");
	}
}
