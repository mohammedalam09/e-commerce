package com.ecommerce.inventory.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderSagaCommand(
		Operation operation,
		UUID orderId,
		UUID customerId,
		List<Item> items) {

	public enum Operation {
		RESERVE,
		RELEASE,
		CONFIRM
	}

	public record Item(
			UUID productId,
			int quantity,
			String sku,
			BigDecimal unitPrice,
			String currency) {
	}
}
