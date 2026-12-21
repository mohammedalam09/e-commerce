package com.ecommerce.shipping.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateShipmentRequest(
        @NotNull @Positive Long orderId,
        @NotNull @Positive Long sellerId,
        @NotEmpty List<@NotNull @Positive Long> orderItemIds,
        String courierId,
        @NotNull @Valid ShippingAddressRequest shippingAddress,
        LocalDate estimatedDeliveryDate) {
}
