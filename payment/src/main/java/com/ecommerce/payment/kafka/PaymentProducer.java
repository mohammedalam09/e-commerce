package com.ecommerce.payment.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.dto.NotificationEvent;

@Component
public class PaymentProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String paymentEventsTopic;
    private final String notificationEventsTopic;

    public PaymentProducer(
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${payment.kafka.payment-events-topic}") String paymentEventsTopic,
            @Value("${payment.kafka.notification-events-topic}") String notificationEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.paymentEventsTopic = paymentEventsTopic;
        this.notificationEventsTopic = notificationEventsTopic;
    }

    public void publish(PaymentEvent event) {
        publish(paymentEventsTopic, event.paymentId().toString(), event, "payment event");
    }

    public void publishNotification(NotificationEvent event) {
        publish(notificationEventsTopic, event.eventId(), event, "notification event");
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
