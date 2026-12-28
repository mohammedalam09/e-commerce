package com.ecommerce.order.dto;

import java.util.UUID;

import com.ecommerce.order.entity.OrderDeliveryAddress;

public record CustomerAddress(
		UUID id,
		String recipientName,
		String phoneNumber,
		String addressLine1,
		String addressLine2,
		String city,
		String stateProvince,
		String postalCode,
		String country,
		boolean defaultAddress) {

	public OrderDeliveryAddress toDeliveryAddress() {
		return new OrderDeliveryAddress(
				id,
				recipientName,
				phoneNumber,
				addressLine1,
				addressLine2,
				city,
				stateProvince,
				postalCode,
				country);
	}
}
