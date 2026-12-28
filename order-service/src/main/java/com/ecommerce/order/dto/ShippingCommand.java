package com.ecommerce.order.dto;

import java.util.List;
import java.util.UUID;

import com.ecommerce.order.entity.OrderDeliveryAddress;

public record ShippingCommand(
		UUID orderId,
		UUID customerId,
		String customerEmail,
		String customerPhone,
		List<Item> items,
		OrderDeliveryAddress address) {

	public record Item(UUID productId, int quantity) {
	}
}
