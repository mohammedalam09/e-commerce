package com.ecommerce.shipping.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.shipping.dto.CarrierTrackingEvent;
import com.ecommerce.shipping.service.ShippingService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ShippingConsumer {

    private final ShippingService shippingService;

    @KafkaListener(topics = "${shipping.kafka.carrier-events-topic}")
    public void consumeCarrierEvent(CarrierTrackingEvent event) {
        shippingService.updateShipmentStatus(event.shipmentId(), event);
    }
}
