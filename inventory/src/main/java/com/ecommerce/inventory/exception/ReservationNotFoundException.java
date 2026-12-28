package com.ecommerce.inventory.exception;

import java.util.UUID;

public class ReservationNotFoundException extends RuntimeException {

	public ReservationNotFoundException(Long orderId) {
		super("No stock reservations found for order " + orderId);
	}

	public ReservationNotFoundException(UUID orderId) {
		super("No stock reservations found for order " + orderId);
	}
}
