package com.ecommerce.cart.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CheckoutItemRequest(
		@NotNull UUID productId,
		@Positive int quantity) {
}
