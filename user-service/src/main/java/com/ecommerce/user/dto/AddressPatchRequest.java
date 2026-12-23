package com.ecommerce.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressPatchRequest(
		@Pattern(regexp = ".*\\S.*") @Size(max = 50) String label,
		@Pattern(regexp = ".*\\S.*") @Size(max = 150) String recipientName,
		@Pattern(regexp = ".*\\S.*") @Size(max = 30) String phoneNumber,
		@Pattern(regexp = ".*\\S.*") @Size(max = 255) String addressLine1,
		@Size(max = 255) String addressLine2,
		@Pattern(regexp = ".*\\S.*") @Size(max = 100) String city,
		@Pattern(regexp = ".*\\S.*") @Size(max = 100) String stateProvince,
		@Pattern(regexp = ".*\\S.*") @Size(max = 20) String postalCode,
		@Pattern(regexp = ".*\\S.*") @Size(max = 100) String country,
		Boolean defaultAddress) {
}
