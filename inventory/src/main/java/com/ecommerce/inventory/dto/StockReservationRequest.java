package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockReservationRequest(
		@NotNull @Positive Long orderId,
		@NotNull @Positive Long orderItemId,
		@NotBlank String productId,
		@NotNull @Positive Long sellerId,
		@NotNull @Positive Long warehouseId,
		@NotNull @Positive Integer quantity) {
}
