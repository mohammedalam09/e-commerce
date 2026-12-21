package com.ecommerce.shipping.dto;

import java.time.LocalDateTime;

import com.ecommerce.shipping.entity.ShipmentStatus;

public record CarrierTrackingEvent(
        String shipmentId,
        ShipmentStatus status,
        String currentLocation,
        String description,
        LocalDateTime eventTime) {
}
