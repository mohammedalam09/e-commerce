package com.ecommerce.order.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.ecommerce.order.exception.OrderCannotBeCancelledException;

public record Order(
		UUID id,
		UUID customerId,
		String customerEmail,
		OrderStatus status,
		List<OrderItem> items,
		Instant cartUpdatedAt,
		Instant createdAt) {

	public Order {
		items = List.copyOf(items);
	}

	public static Order place(
			UUID id,
			UUID customerId,
			String customerEmail,
			List<OrderItem> items,
			Instant cartUpdatedAt) {
		return new Order(
				id,
				customerId,
				customerEmail,
				OrderStatus.PENDING,
				items,
				cartUpdatedAt,
				Instant.now().truncatedTo(ChronoUnit.MILLIS));
	}

	public Order cancel() {
		if (status != OrderStatus.CONFIRMED) {
			throw new OrderCannotBeCancelledException();
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CANCELLED, items, cartUpdatedAt, createdAt);
	}

	public Order confirm(List<OrderItem> reservedItems) {
		if (status != OrderStatus.PENDING) {
			return this;
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CONFIRMED, reservedItems, cartUpdatedAt, createdAt);
	}

	public Order fail() {
		if (status != OrderStatus.PENDING) {
			return this;
		}
		return new Order(id, customerId, customerEmail, OrderStatus.FAILED, items, cartUpdatedAt, createdAt);
	}
}
