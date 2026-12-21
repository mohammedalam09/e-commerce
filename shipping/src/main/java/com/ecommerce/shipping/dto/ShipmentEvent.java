package com.ecommerce.shipping.dto;

import java.time.LocalDateTime;

import com.ecommerce.shipping.entity.ShipmentStatus;

public record ShipmentEvent(
        String eventType,
        String shipmentId,
        String shipmentNumber,
        Long orderId,
        ShipmentStatus status,
        LocalDateTime occurredAt) {
}
