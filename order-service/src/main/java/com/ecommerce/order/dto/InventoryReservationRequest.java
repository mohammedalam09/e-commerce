package com.ecommerce.order.dto;

import java.util.List;
import java.util.UUID;

public record InventoryReservationRequest(UUID orderId, List<Item> items) {

	public record Item(UUID productId, int quantity) {
	}
}
