package com.ecommerce.order.entity;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItem(
		UUID productId,
		int quantity,
		String sku,
		BigDecimal unitPrice,
		String currency) {
}
