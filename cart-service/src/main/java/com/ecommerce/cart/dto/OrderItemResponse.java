package com.ecommerce.cart.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
		UUID productId,
		int quantity,
		String sku,
		BigDecimal unitPrice,
		String currency) {
}
