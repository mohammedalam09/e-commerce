package com.ecommerce.shippingservice.api;

import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateShipmentRequest(
		@NotNull UUID orderId,
		@NotBlank @Size(max = 120) String recipientName,
		@NotBlank @Size(max = 32) String phoneNumber,
		@NotBlank @Size(max = 255) String addressLine1,
		@NotBlank @Size(max = 120) String city,
		@NotBlank @Size(max = 120) String state,
		@NotBlank @Size(max = 120) String country,
		@NotBlank @Size(max = 24) String postalCode) {}
