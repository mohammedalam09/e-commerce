package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public final class CheckoutParticipantRequests {
	private CheckoutParticipantRequests() {}

	public record AuthorizePayment(UUID customerId, BigDecimal amount, String paymentMethod, String currency) {}
	public record ShippingRequest(UUID customerId, Destination destination) {}
	public record Destination(UUID orderId, String recipientName, String phoneNumber, String addressLine1,
			String city, String state, String country, String postalCode) {}
	public record OrderNotification(UUID orderId, UUID customerId, String email) {}
	public record PaymentResult(String status) {}
}
