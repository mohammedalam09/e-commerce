package com.ecommerce.order.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record PlaceOrderRequest(
		@NotEmpty List<@Valid OrderItemRequest> items,
		@NotNull CheckoutPaymentMethod paymentMethod,
		@NotNull @Valid ShippingDestination shippingDestination) {
}
