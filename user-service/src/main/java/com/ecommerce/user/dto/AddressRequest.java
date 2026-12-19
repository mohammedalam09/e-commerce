package com.ecommerce.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
		@NotBlank @Size(max = 50) String label,
		@NotBlank @Size(max = 150) String recipientName,
		@NotBlank @Size(max = 30) String phoneNumber,
		@NotBlank @Size(max = 255) String addressLine1,
		@Size(max = 255) String addressLine2,
		@NotBlank @Size(max = 100) String city,
		@NotBlank @Size(max = 100) String stateProvince,
		@NotBlank @Size(max = 20) String postalCode,
		@NotBlank @Size(max = 100) String country,
		boolean defaultAddress) {
}
