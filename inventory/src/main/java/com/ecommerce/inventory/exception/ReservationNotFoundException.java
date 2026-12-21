package com.ecommerce.inventory.exception;

public class ReservationNotFoundException extends RuntimeException {

	public ReservationNotFoundException(Long orderId) {
		super("No stock reservations found for order " + orderId);
	}
}
