package com.ecommerce.paymentservice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.entity.PaymentMethod;
import com.ecommerce.paymentservice.entity.PaymentStatus;

class PaymentSagaStateTests {
	@Test
	void authorizationCaptureAndRefundAreIdempotentPersistableTransitions() {
		Payment payment = new Payment(UUID.randomUUID(), UUID.randomUUID(),
				new BigDecimal("29.99"), PaymentMethod.UPI, "order-key");

		payment.authorize(false);
		payment.authorize(false);
		assertEquals(PaymentStatus.AUTHORIZED, payment.getStatus());
		payment.capture();
		payment.capture();
		assertEquals(PaymentStatus.CAPTURED, payment.getStatus());
		payment.compensate();
		payment.compensate();
		assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
	}

	@Test
	void declinedAuthorizationCanBeVoided() {
		Payment payment = new Payment(UUID.randomUUID(), UUID.randomUUID(),
				new BigDecimal("10.00"), PaymentMethod.CREDIT_CARD, "order-key");
		payment.authorize(true);
		assertEquals(PaymentStatus.DECLINED, payment.getStatus());
		payment.compensate();
		assertEquals(PaymentStatus.VOIDED, payment.getStatus());
	}
}
