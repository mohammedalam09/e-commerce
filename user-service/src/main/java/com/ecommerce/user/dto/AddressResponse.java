package com.ecommerce.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.user.entity.Address;

public record AddressResponse(
		UUID id,
		String label,
		String recipientName,
		String phoneNumber,
		String addressLine1,
		String addressLine2,
		String city,
		String stateProvince,
		String postalCode,
		String country,
		boolean defaultAddress,
		Instant createdAt,
		Instant updatedAt) {

	public static AddressResponse from(Address address) {
		return new AddressResponse(
				address.getId(),
				address.getLabel(),
				address.getRecipientName(),
				address.getPhoneNumber(),
				address.getAddressLine1(),
				address.getAddressLine2(),
				address.getCity(),
				address.getStateProvince(),
				address.getPostalCode(),
				address.getCountry(),
				address.isDefaultAddress(),
				address.getCreatedAt(),
				address.getUpdatedAt());
	}
}
