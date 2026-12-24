package com.ecommerce.cart.dto;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusEvent(
		UUID orderId,
		UUID customerId,
		String status,
		Instant cartUpdatedAt) {
}
