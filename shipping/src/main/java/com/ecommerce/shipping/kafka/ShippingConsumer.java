package com.ecommerce.shipping.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.shipping.dto.CarrierTrackingEvent;
import com.ecommerce.shipping.dto.OrderShippingCommand;
import com.ecommerce.shipping.service.ShippingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;

@Component
public class ShippingConsumer {

    private final ShippingService shippingService;
    private final ObjectMapper objectMapper;

    public ShippingConsumer(ShippingService shippingService, ObjectMapper objectMapper) {
        this.shippingService = shippingService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${shipping.kafka.carrier-events-topic}")
    public void consumeCarrierEvent(String json) throws IOException {
        CarrierTrackingEvent event = objectMapper.readValue(json, CarrierTrackingEvent.class);
        shippingService.updateShipmentStatus(event.shipmentId(), event);
    }

    @KafkaListener(topics = "${shipping.kafka.order-commands-topic}")
    public void consumeOrderCommand(String json) throws IOException {
        shippingService.createShipment(objectMapper.readValue(json, OrderShippingCommand.class));
    }
}
