package com.ecommerce.cart.entity;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItem(
		UUID productId,
		int quantity,
		String productName,
		BigDecimal price) {
}
