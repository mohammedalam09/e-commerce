package com.ecommerce.shipping.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.shipping.dto.CreateShipmentRequest;
import com.ecommerce.shipping.dto.ShipmentTrackingResponse;
import com.ecommerce.shipping.dto.UpdateShipmentStatusRequest;
import com.ecommerce.shipping.entity.Shipment;
import com.ecommerce.shipping.service.ShippingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/shipments")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shippingService;

    @PostMapping
    public ResponseEntity<Shipment> createShipment(@Valid @RequestBody CreateShipmentRequest request) {
        Shipment shipment = shippingService.createShipment(request);
        return ResponseEntity.created(URI.create("/shipments/" + shipment.getId())).body(shipment);
    }

    @GetMapping("/{shipmentId}")
    public Shipment getShipment(@PathVariable String shipmentId) {
        return shippingService.getShipment(shipmentId);
    }

    @GetMapping("/order/{orderId}")
    public List<Shipment> getShipmentsByOrder(@PathVariable Long orderId) {
        return shippingService.getShipmentsByOrder(orderId);
    }

    @PutMapping("/{shipmentId}/status")
    public Shipment updateShipmentStatus(
            @PathVariable String shipmentId,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {
        return shippingService.updateShipmentStatus(shipmentId, request);
    }

    @GetMapping("/track/{trackingNumber}")
    public ShipmentTrackingResponse trackShipment(@PathVariable String trackingNumber) {
        return ShipmentTrackingResponse.from(shippingService.getShipmentByTrackingNumber(trackingNumber));
    }
}
