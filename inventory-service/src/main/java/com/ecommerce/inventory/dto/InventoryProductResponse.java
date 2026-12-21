package com.ecommerce.inventory.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.ecommerce.inventory.entity.InventoryProduct;

public record InventoryProductResponse(
		UUID id,
		String sku,
		String name,
		String description,
		String brand,
		String color,
		String size,
		BigDecimal price,
		String currency,
		int availableQuantity,
		int reservedQuantity,
		boolean active,
		Instant createdAt,
		Instant updatedAt) {

	public static InventoryProductResponse from(InventoryProduct product) {
		return new InventoryProductResponse(
				product.getId(), product.getSku(), product.getName(), product.getDescription(),
				product.getBrand(), product.getColor(), product.getSize(), product.getPrice(),
				product.getCurrency(), product.getAvailableQuantity(), product.getReservedQuantity(),
				product.isActive(), product.getCreatedAt(), product.getUpdatedAt());
	}
}
