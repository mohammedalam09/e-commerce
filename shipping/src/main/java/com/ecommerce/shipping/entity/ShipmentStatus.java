package com.ecommerce.shipping.entity;

public enum ShipmentStatus {
    SHIPMENT_CREATED,
    PICKUP_SCHEDULED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    DELIVERY_FAILED,
    RETURNED
}
