package com.ecommerce.shipping.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.shipping.dto.CarrierTrackingEvent;
import com.ecommerce.shipping.service.ShippingService;

@Component
public class ShippingConsumer {

    private final ShippingService shippingService;

    public ShippingConsumer(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    @KafkaListener(topics = "${shipping.kafka.carrier-events-topic}")
    public void consumeCarrierEvent(CarrierTrackingEvent event) {
        shippingService.updateShipmentStatus(event.shipmentId(), event);
    }
}
