package com.ecommerce.order.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.exception.OrderCannotBeCancelledException;

public record Order(
		UUID id,
		UUID customerId,
		String customerEmail,
		OrderStatus status,
		List<OrderItem> items,
		Instant createdAt) {

	public Order {
		items = List.copyOf(items);
	}

	public static Order place(
			UUID id, UUID customerId, String customerEmail, PlaceOrderRequest request) {
		return new Order(
				id,
				customerId,
				customerEmail,
				OrderStatus.PENDING,
				request.items().stream()
						.map(item -> new OrderItem(item.productId(), item.quantity()))
						.toList(),
				Instant.now().truncatedTo(ChronoUnit.MILLIS));
	}

	public Order cancel() {
		if (status != OrderStatus.PENDING) {
			throw new OrderCannotBeCancelledException();
		}
		return new Order(id, customerId, customerEmail, OrderStatus.CANCELLED, items, createdAt);
	}
}
