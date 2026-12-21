package com.ecommerce.paymentservice.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.entity.PaymentMethod;
import com.ecommerce.paymentservice.entity.PaymentStatus;

public record PaymentResponse(UUID id, UUID orderId, BigDecimal amount, PaymentMethod paymentMethod,
		PaymentStatus status, Instant createdAt, Instant updatedAt) {
	public static PaymentResponse from(Payment p) {
		return new PaymentResponse(p.getId(), p.getOrderId(), p.getAmount(), p.getPaymentMethod(),
				p.getStatus(), p.getCreatedAt(), p.getUpdatedAt());
	}
}
