package com.ecommerce.inventory.dto;

import java.time.LocalDateTime;

import com.ecommerce.inventory.entity.ReservationStatus;
import com.ecommerce.inventory.entity.StockReservation;

public record StockReservationResponse(
		Long reservationId,
		Long orderId,
		Long orderItemId,
		String productId,
		Long sellerId,
		Long warehouseId,
		Integer quantity,
		ReservationStatus reservationStatus,
		LocalDateTime createdAt) {

	public static StockReservationResponse from(StockReservation reservation) {
		return new StockReservationResponse(
				reservation.getReservationId(),
				reservation.getOrderId(),
				reservation.getOrderItemId(),
				reservation.getProductId(),
				reservation.getSellerId(),
				reservation.getWarehouseId(),
				reservation.getQuantity(),
				reservation.getReservationStatus(),
				reservation.getCreatedAt());
	}
}
