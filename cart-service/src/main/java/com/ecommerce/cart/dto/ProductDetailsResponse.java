package com.ecommerce.cart.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductDetailsResponse(
		UUID id,
		String sku,
		String brand,
		String color,
		String size,
		BigDecimal price,
		String currency,
		int availableQuantity,
		Instant createdAt,
		Instant updatedAt) {
}
