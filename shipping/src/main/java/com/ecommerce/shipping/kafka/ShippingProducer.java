package com.ecommerce.shipping.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.shipping.dto.ShipmentEvent;

@Component
public class ShippingProducer {

    private final KafkaTemplate<String, ShipmentEvent> kafkaTemplate;
    private final String shipmentEventsTopic;

    public ShippingProducer(
            KafkaTemplate<String, ShipmentEvent> kafkaTemplate,
            @Value("${shipping.kafka.shipment-events-topic}") String shipmentEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.shipmentEventsTopic = shipmentEventsTopic;
    }

    public void publish(ShipmentEvent event) {
        try {
            kafkaTemplate.send(shipmentEventsTopic, event.shipmentId(), event)
                    .get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing shipment event", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Unable to publish shipment event to Kafka", exception);
        }
    }
}
