package com.ecommerce.shipping.dto;

import java.util.List;
import java.util.UUID;

public record OrderShippingCommand(
        UUID orderId,
        UUID customerId,
        String customerEmail,
        String customerPhone,
        List<Item> items,
        Address address) {

    public record Item(UUID productId, int quantity) {
    }

    public record Address(
            UUID addressId,
            String recipientName,
            String phoneNumber,
            String addressLine1,
            String addressLine2,
            String city,
            String stateProvince,
            String postalCode,
            String country) {
    }
}
