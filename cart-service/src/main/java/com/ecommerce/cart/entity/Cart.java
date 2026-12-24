package com.ecommerce.cart.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record Cart(
		UUID userId,
		List<CartItem> items,
		Instant createdAt,
		Instant updatedAt) {

	public Cart {
		items = items != null ? new ArrayList<>(items) : new ArrayList<>();
	}

	public static Cart create(UUID userId) {
		Instant now = Instant.now();
		return new Cart(userId, new ArrayList<>(), now, now);
	}

	public Cart addItem(CartItem item) {
		List<CartItem> updatedItems = new ArrayList<>(items);
		updatedItems.stream()
				.filter(existing -> existing.productId().equals(item.productId()))
				.findFirst()
				.ifPresentOrElse(
						existing -> {
							updatedItems.remove(existing);
							updatedItems.add(new CartItem(
									existing.productId(),
									existing.quantity() + item.quantity(),
									item.productName(),
									item.price()));
						},
						() -> updatedItems.add(item));
		return new Cart(userId, updatedItems, createdAt, Instant.now());
	}

	public Cart removeItem(UUID productId) {
		List<CartItem> updatedItems = items.stream()
				.filter(item -> !item.productId().equals(productId))
				.toList();
		return new Cart(userId, updatedItems, createdAt, Instant.now());
	}

	public Cart clear() {
		return new Cart(userId, new ArrayList<>(), createdAt, Instant.now());
	}
}
