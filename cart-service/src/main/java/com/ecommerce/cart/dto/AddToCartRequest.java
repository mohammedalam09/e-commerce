package com.ecommerce.cart.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddToCartRequest(
		@NotNull UUID productId,
		@Positive int quantity) {
}
