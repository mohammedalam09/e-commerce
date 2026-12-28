package com.ecommerce.shipping.dto;

import java.time.LocalDate;

public record CarrierShipmentResponse(
        String trackingNumber,
        String courierId,
        LocalDate estimatedDeliveryDate) {
}
