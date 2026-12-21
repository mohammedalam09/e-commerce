package com.ecommerce.inventory.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ReservationRequest(
		@NotNull UUID orderId,
		@NotEmpty List<@Valid ReservationItemRequest> items) {
}
