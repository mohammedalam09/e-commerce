package com.ecommerce.payment.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.payment.dto.PaymentCommand;
import com.ecommerce.payment.dto.PaymentWebhookRequest;
import com.ecommerce.payment.service.PaymentService;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentConsumer {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public PaymentConsumer(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${payment.kafka.gateway-events-topic}")
    public void consumeGatewayEvent(String json) throws JacksonException {
        PaymentWebhookRequest event = objectMapper.readValue(json, PaymentWebhookRequest.class);
        paymentService.processGatewayCallback(event);
    }

    @KafkaListener(topics = "${payment.kafka.payment-commands-topic}")
    public void consumePaymentCommand(String json) throws JacksonException {
        paymentService.initiatePayment(objectMapper.readValue(json, PaymentCommand.class));
    }
}
