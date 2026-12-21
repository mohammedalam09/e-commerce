package com.ecommerce.shipping.dto;

import java.time.LocalDate;
import java.util.List;

import com.ecommerce.shipping.entity.Shipment;
import com.ecommerce.shipping.entity.ShipmentStatus;
import com.ecommerce.shipping.entity.ShipmentTracking;

public record ShipmentTrackingResponse(
        String shipmentNumber,
        String trackingNumber,
        String courierId,
        ShipmentStatus status,
        LocalDate estimatedDeliveryDate,
        List<ShipmentTracking> trackingHistory) {

    public static ShipmentTrackingResponse from(Shipment shipment) {
        return new ShipmentTrackingResponse(
                shipment.getShipmentNumber(),
                shipment.getTrackingNumber(),
                shipment.getCourierId(),
                shipment.getShipmentStatus(),
                shipment.getEstimatedDeliveryDate(),
                shipment.getTrackingHistory() == null ? List.of() : List.copyOf(shipment.getTrackingHistory()));
    }
}
