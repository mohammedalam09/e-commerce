package com.ecommerce.order.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;

public record OrderResponse(
		UUID id,
		OrderStatus status,
		List<OrderItemResponse> items,
		Instant createdAt) {

	public static OrderResponse from(Order order) {
		return new OrderResponse(
				order.id(),
				order.status(),
				order.items().stream().map(OrderItemResponse::from).toList(),
				order.createdAt());
	}
}
