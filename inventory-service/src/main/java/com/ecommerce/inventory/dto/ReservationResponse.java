package com.ecommerce.inventory.dto;

import java.util.UUID;

import com.ecommerce.inventory.entity.InventoryReservation;
import com.ecommerce.inventory.entity.ReservationStatus;

public record ReservationResponse(UUID orderId, ReservationStatus status) {

	public static ReservationResponse from(InventoryReservation reservation) {
		return new ReservationResponse(reservation.getOrderId(), reservation.getStatus());
	}
}
