package com.ecommerce.shipping.controller;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.shipping.dto.CarrierCreateShipmentRequest;
import com.ecommerce.shipping.dto.CarrierShipmentResponse;

@Profile("!production")
@RestController
@RequestMapping("/mock-carrier/shipments")
public class MockCourierController {

    @PostMapping
    public CarrierShipmentResponse createShipment(@RequestBody CarrierCreateShipmentRequest request) {
        if (request.orderId() == null || request.address() == null || request.items() == null
                || request.items().isEmpty()) {
            throw new IllegalArgumentException("Courier shipment requires an order, address, and items");
        }
        return new CarrierShipmentResponse(
                "MOCK-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(),
                "MOCK-COURIER",
                LocalDate.now().plusDays(5));
    }
}
