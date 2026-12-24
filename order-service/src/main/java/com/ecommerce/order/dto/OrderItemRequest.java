package com.ecommerce.order.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
		@NotNull UUID productId,
		@Positive int quantity) {
}
