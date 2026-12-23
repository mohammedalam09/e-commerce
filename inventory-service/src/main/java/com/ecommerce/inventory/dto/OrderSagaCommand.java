package com.ecommerce.inventory.dto;

import java.util.List;
import java.util.UUID;

public record OrderSagaCommand(
		Operation operation,
		UUID orderId,
		UUID customerId,
		List<Item> items) {

	public enum Operation {
		RESERVE,
		RELEASE
	}

	public record Item(UUID productId, int quantity) {
	}
}
