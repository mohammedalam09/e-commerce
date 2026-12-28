package com.ecommerce.shipping.dto;

import java.util.List;
import java.util.UUID;

public record CarrierCreateShipmentRequest(
        UUID orderId,
        UUID customerId,
        String customerEmail,
        String customerPhone,
        List<OrderShippingCommand.Item> items,
        OrderShippingCommand.Address address) {
}
