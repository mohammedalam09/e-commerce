package com.ecommerce.cart.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
		@NotEmpty List<@Valid CheckoutItemRequest> items,
		@NotNull CheckoutPaymentMethod paymentMethod,
		@NotNull @Valid ShippingDestination shippingDestination) {
}
