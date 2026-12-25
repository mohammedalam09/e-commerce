package com.ecommerce.inventory.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record InventoryRequest(
		@NotBlank String productId,
		@NotNull @Positive Long sellerId,
		@NotNull @Positive Long warehouseId,
		@NotNull @PositiveOrZero Integer quantity,
		String sku,
		String brand,
		String color,
		String size,
		@DecimalMin("0") BigDecimal price,
		@Size(min = 3, max = 3) String currency,
		Boolean active) {

	public InventoryRequest(
			String productId,
			Long sellerId,
			Long warehouseId,
			Integer quantity) {
		this(productId, sellerId, warehouseId, quantity,
				"SKU-" + productId, null, null, null,
				BigDecimal.ZERO, "USD", true);
	}
}
