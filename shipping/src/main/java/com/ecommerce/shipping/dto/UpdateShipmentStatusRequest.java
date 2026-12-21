package com.ecommerce.shipping.dto;

import com.ecommerce.shipping.entity.ShipmentStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateShipmentStatusRequest(
        @NotNull ShipmentStatus status,
        String currentLocation,
        String description) {
}
