package com.ecommerce.payment.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.payment.dto.PaymentEvent;

@Component
public class PaymentProducer {

    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    private final String paymentEventsTopic;

    public PaymentProducer(
            KafkaTemplate<String, PaymentEvent> kafkaTemplate,
            @Value("${payment.kafka.payment-events-topic}") String paymentEventsTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.paymentEventsTopic = paymentEventsTopic;
    }

    public void publish(PaymentEvent event) {
        try {
            kafkaTemplate.send(paymentEventsTopic, event.paymentId().toString(), event)
                    .get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while publishing payment event", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("Unable to publish payment event to Kafka", exception);
        }
    }
}
