package com.ecommerce.order.dto;

import java.util.UUID;

public record PaymentStatusEvent(
		String eventType,
		Long paymentId,
		UUID orderReference,
		UUID customerReference,
		String customerEmail,
		String customerPhone,
		String status) {
}
