package com.ecommerce.cart.dto;

import java.util.List;

public record OrderRequest(List<OrderItemRequest> items, CheckoutPaymentMethod paymentMethod,
		ShippingDestination shippingDestination) {
}
