package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(
		@NotNull Integer quantityDelta,
		@NotBlank @Size(max = 500) String reason) {
}
