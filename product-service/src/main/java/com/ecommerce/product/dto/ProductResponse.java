package com.ecommerce.product.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.ecommerce.product.entity.Product;

public record ProductResponse(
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

	public static ProductResponse from(Product product) {
		return new ProductResponse(
				product.getId(),
				product.getSku(),
				product.getBrand(),
				product.getColor(),
				product.getSize(),
				product.getPrice(),
				product.getCurrency(),
				product.getAvailableQuantity(),
				product.getCreatedAt(),
				product.getUpdatedAt());
	}
}
