package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;

public record InventoryRequest(
		@NotBlank String productId,
		@NotNull @Positive Long sellerId,
		@NotNull @Positive Long warehouseId,
		@NotNull @PositiveOrZero Integer quantity) {
}
