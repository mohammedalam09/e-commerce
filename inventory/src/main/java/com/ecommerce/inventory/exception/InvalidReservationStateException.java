package com.ecommerce.inventory.exception;

public class InvalidReservationStateException extends RuntimeException {

	public InvalidReservationStateException(Long orderId) {
		super("Stock reservations for order " + orderId + " are not all in the required state");
	}
}
