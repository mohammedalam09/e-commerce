package com.ecommerce.payment.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.payment.dto.PaymentWebhookRequest;
import com.ecommerce.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentConsumer {

    private final PaymentService paymentService;

    @KafkaListener(topics = "${payment.kafka.gateway-events-topic}")
    public void consumeGatewayEvent(PaymentWebhookRequest event) {
        paymentService.processGatewayCallback(event);
    }
}
