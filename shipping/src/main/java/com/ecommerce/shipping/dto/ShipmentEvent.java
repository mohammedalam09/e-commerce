package com.ecommerce.shipping.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.ecommerce.shipping.entity.ShipmentStatus;

public record ShipmentEvent(
        String eventType,
        String shipmentId,
        String shipmentNumber,
        Long orderId,
        ShipmentStatus status,
        LocalDateTime occurredAt,
        UUID orderReference,
        UUID customerReference,
        String customerEmail,
        String customerPhone,
        String trackingNumber) {

    public ShipmentEvent(
            String eventType,
            String shipmentId,
            String shipmentNumber,
            Long orderId,
            ShipmentStatus status,
            LocalDateTime occurredAt) {
        this(eventType, shipmentId, shipmentNumber, orderId, status, occurredAt, null, null, null, null, null);
    }
}
