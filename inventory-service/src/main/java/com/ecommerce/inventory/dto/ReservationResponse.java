package com.ecommerce.inventory.dto;

import java.util.UUID;
import java.math.BigDecimal;
import java.util.List;

import com.ecommerce.inventory.entity.InventoryReservation;
import com.ecommerce.inventory.entity.InventoryReservationItem;
import com.ecommerce.inventory.entity.ReservationStatus;

public record ReservationResponse(UUID orderId, ReservationStatus status, List<Item> items) {

	public record Item(UUID productId, int quantity, String sku, BigDecimal unitPrice, String currency) {
		static Item from(InventoryReservationItem item) {
			return new Item(
					item.getProductId(),
					item.getQuantity(),
					item.getSku(),
					item.getUnitPrice(),
					item.getCurrency());
		}
	}

	public static ReservationResponse from(InventoryReservation reservation) {
		return new ReservationResponse(
				reservation.getOrderId(),
				reservation.getStatus(),
				reservation.getItems().stream().map(Item::from).toList());
	}
}
