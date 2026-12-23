package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.ecommerce.order.entity.OrderItem;

public record OrderItemResponse(
		UUID productId,
		int quantity,
		String sku,
		BigDecimal unitPrice,
		String currency) {

	public static OrderItemResponse from(OrderItem item) {
		return new OrderItemResponse(
				item.productId(),
				item.quantity(),
				item.sku(),
				item.unitPrice(),
				item.currency());
	}
}
