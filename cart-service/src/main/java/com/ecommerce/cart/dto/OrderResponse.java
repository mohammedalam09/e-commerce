package com.ecommerce.cart.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
		UUID id,
		String status,
		List<OrderItemResponse> items,
		String paymentMethod,
		ShippingDestination shippingDestination,
		Instant createdAt) {
}
