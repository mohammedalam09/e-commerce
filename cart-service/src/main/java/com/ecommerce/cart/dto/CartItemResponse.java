package com.ecommerce.cart.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.ecommerce.cart.entity.CartItem;

public record CartItemResponse(
		UUID productId,
		int quantity,
		String productName,
		BigDecimal price) {

	public static CartItemResponse from(CartItem item) {
		return new CartItemResponse(
				item.productId(),
				item.quantity(),
				item.productName(),
				item.price());
	}
}
