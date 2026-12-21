package com.ecommerce.shippingservice.api;

import com.ecommerce.shippingservice.entity.ShipmentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateShipmentStatusRequest(@NotNull ShipmentStatus status) {}
