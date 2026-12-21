package com.ecommerce.order.dto;

import java.util.UUID;

import com.ecommerce.order.entity.OrderItem;

public record OrderItemResponse(UUID productId, int quantity) {

	public static OrderItemResponse from(OrderItem item) {
		return new OrderItemResponse(item.productId(), item.quantity());
	}
}
