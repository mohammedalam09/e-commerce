package com.ecommerce.inventory.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderSagaResult(
		UUID orderId,
		UUID customerId,
		String status,
		List<Item> items,
		String failureReason) {

	public record Item(UUID productId, int quantity, String sku, BigDecimal unitPrice, String currency) {
	}
}
