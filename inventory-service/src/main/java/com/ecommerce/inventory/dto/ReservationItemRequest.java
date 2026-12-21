package com.ecommerce.inventory.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationItemRequest(
		@NotNull UUID productId,
		@Positive int quantity) {
}
