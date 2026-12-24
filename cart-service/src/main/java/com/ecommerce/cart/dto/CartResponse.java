package com.ecommerce.cart.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ecommerce.cart.entity.Cart;

public record CartResponse(
		UUID userId,
		List<CartItemResponse> items,
		Instant createdAt,
		Instant updatedAt) {

	public static CartResponse from(Cart cart) {
		return new CartResponse(
				cart.userId(),
				cart.items().stream().map(CartItemResponse::from).toList(),
				cart.createdAt(),
				cart.updatedAt());
	}
}
