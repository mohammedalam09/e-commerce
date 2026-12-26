package com.ecommerce.order.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.ecommerce.order.exception.OrderCannotBeCancelledException;
import com.ecommerce.order.dto.ShippingDestination;

public record Order(
		UUID id,
		UUID customerId,
		String customerEmail,
		OrderStatus status,
		List<OrderItem> items,
		String paymentMethod,
		ShippingDestination shippingDestination,
		OrderSagaStage sagaStage,
		Instant cartUpdatedAt,
		Instant createdAt) {

	public Order {
		items = List.copyOf(items);
		if (sagaStage == null) sagaStage = OrderSagaStage.RESERVING;
	}

	public static Order place(
			UUID id,
			UUID customerId,
			String customerEmail,
			List<OrderItem> items,
			String paymentMethod,
			ShippingDestination shippingDestination,
			Instant cartUpdatedAt) {
		return new Order(
				id,
				customerId,
				customerEmail,
				OrderStatus.PENDING,
				items,
				paymentMethod,
				shippingDestination,
				OrderSagaStage.RESERVING,
				cartUpdatedAt,
				Instant.now().truncatedTo(ChronoUnit.MILLIS));
	}

	public Order cancel() {
		if (status != OrderStatus.CONFIRMED) {
			throw new OrderCannotBeCancelledException();
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CANCELLED, items,
				paymentMethod, shippingDestination, OrderSagaStage.COMPLETE, cartUpdatedAt, createdAt);
	}

	public Order confirm(List<OrderItem> reservedItems) {
		if (status != OrderStatus.PENDING) {
			return this;
		}
		return new Order(
				id, customerId, customerEmail, OrderStatus.CONFIRMED, reservedItems,
				paymentMethod, shippingDestination, OrderSagaStage.NOTIFICATION_PENDING, cartUpdatedAt, createdAt);
	}

	public Order withStage(OrderSagaStage nextStage) {
		return new Order(id, customerId, customerEmail, status, items, paymentMethod,
				shippingDestination, nextStage, cartUpdatedAt, createdAt);
	}

	public Order withItemsAndStage(List<OrderItem> updatedItems, OrderSagaStage nextStage) {
		return new Order(id, customerId, customerEmail, status, updatedItems, paymentMethod,
				shippingDestination, nextStage, cartUpdatedAt, createdAt);
	}

	public Order fail() {
		if (status != OrderStatus.PENDING) {
			return this;
		}
		return new Order(id, customerId, customerEmail, OrderStatus.FAILED, items,
				paymentMethod, shippingDestination, OrderSagaStage.COMPLETE, cartUpdatedAt, createdAt);
	}
}
