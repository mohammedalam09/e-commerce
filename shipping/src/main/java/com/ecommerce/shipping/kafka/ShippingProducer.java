package com.ecommerce.shipping.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.shipping.dto.ShipmentEvent;
import com.ecommerce.shipping.dto.NotificationEvent;

@Component
public class ShippingProducer {

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String shipmentEventsTopic;
    private final String notificationEventsTopic;

    public ShippingProducer(
            KafkaTemplate<Object, Object> kafkaTemplate,
            @Value("${shipping.kafka.shipment-events-topic}") String shipmentEventsTopic,
            @Value("${shipping.kafka.notification-events-topic}") String notificationEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.shipmentEventsTopic = shipmentEventsTopic;
        this.notificationEventsTopic = notificationEventsTopic;
    }

    public void publish(ShipmentEvent event) {
        publish(shipmentEventsTopic, event.shipmentId(), event, "shipment event");
        if (event.customerReference() != null) {
            String eventId = event.shipmentId() + ":" + event.status() + ":" + event.occurredAt();
            publish(notificationEventsTopic, eventId, new NotificationEvent(
                    eventId,
                    event.eventType(),
                    event.orderReference(),
                    event.customerReference(),
                    event.customerEmail(),
                    event.customerPhone(),
                    event.eventType().replace('_', ' '),
                    "Shipment " + event.shipmentNumber() + " is " + event.status()
                            + (event.trackingNumber() == null ? "." : ". Tracking: " + event.trackingNumber()),
                    event.occurredAt().toInstant(java.time.ZoneOffset.UTC)),
                    "shipment notification");
        }
    }

    private void publish(String topic, String key, Object event, String eventName) {
        try {
            kafkaTemplate.send(topic, key, event)
                    .get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing " + eventName, exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Unable to publish " + eventName + " to Kafka", exception);
        }
    }
}
