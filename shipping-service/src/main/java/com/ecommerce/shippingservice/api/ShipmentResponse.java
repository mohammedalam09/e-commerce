package com.ecommerce.shippingservice.api;

import java.time.Instant;
import java.util.UUID;
import com.ecommerce.shippingservice.entity.Shipment;
import com.ecommerce.shippingservice.entity.ShipmentStatus;

public record ShipmentResponse(UUID id, UUID orderId, ShipmentStatus status, String trackingNumber,
		String recipientName, String phoneNumber, String addressLine1, String city, String state,
		String country, String postalCode, Instant createdAt, Instant updatedAt) {
	public static ShipmentResponse from(Shipment s) {
		return new ShipmentResponse(s.getId(), s.getOrderId(), s.getStatus(), s.getTrackingNumber(),
				s.getRecipientName(), s.getPhoneNumber(), s.getAddressLine1(), s.getCity(), s.getState(),
				s.getCountry(), s.getPostalCode(), s.getCreatedAt(), s.getUpdatedAt());
	}
}
