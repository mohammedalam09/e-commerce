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
		OrderDeliveryAddress deliveryAddress,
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
			OrderDeliveryAddress deliveryAddress,
			Instant cartUpdatedAt) {
		return new Order(
				id,
				customerId,
				customerEmail,
				OrderStatus.PENDING,
				items,
				deliveryAddress,
				cartUpdatedAt,
				Instant.now().truncatedTo(ChronoUnit.MILLIS));
	}

	public Order cancel() {
		if (status != OrderStatus.CONFIRMED) {
			throw new OrderCannotBeCancelledException();
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CANCELLED, items, deliveryAddress, cartUpdatedAt, createdAt);
	}

	public Order awaitPayment(List<OrderItem> reservedItems) {
		if (status != OrderStatus.PENDING) {
			return this;
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.PAYMENT_PENDING, reservedItems, deliveryAddress,
				cartUpdatedAt, createdAt);
	}

	public Order confirm() {
		if (status != OrderStatus.PAYMENT_PENDING) {
			return this;
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CONFIRMED, items, deliveryAddress, cartUpdatedAt, createdAt);
	}

	public Order fail() {
		if (status != OrderStatus.PENDING && status != OrderStatus.PAYMENT_PENDING) {
			return this;
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.FAILED, items, deliveryAddress, cartUpdatedAt, createdAt);
	}
}
