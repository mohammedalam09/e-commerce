package com.ecommerce.order.entity;

import java.util.UUID;

public record OrderDeliveryAddress(
		UUID addressId,
		String recipientName,
		String phoneNumber,
		String addressLine1,
		String addressLine2,
		String city,
		String stateProvince,
		String postalCode,
		String country) {
}
