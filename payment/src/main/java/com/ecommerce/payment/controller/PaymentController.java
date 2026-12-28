package com.ecommerce.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

import com.ecommerce.payment.dto.InitiatePaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.dto.PaymentWebhookRequest;
import com.ecommerce.payment.dto.RefundRequest;
import com.ecommerce.payment.service.PaymentService;
import com.ecommerce.payment.service.PaymentWebhookVerifier;

import jakarta.validation.Valid;
import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentWebhookVerifier webhookVerifier;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public PaymentController(
            PaymentService paymentService,
            PaymentWebhookVerifier webhookVerifier,
            ObjectMapper objectMapper,
            Validator validator) {
        this.paymentService = paymentService;
        this.webhookVerifier = webhookVerifier;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping("/initiate")
    public ResponseEntity<PaymentResponse> initiatePayment(
            @Valid @RequestBody InitiatePaymentRequest request) {
        return ResponseEntity.ok(paymentService.initiatePayment(request));
    }

    @GetMapping("/order/{orderReference}")
    public PaymentResponse getPaymentByOrder(@PathVariable UUID orderReference) {
        return paymentService.getPaymentByOrderReference(orderReference);
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(@PathVariable Long paymentId) {
        return paymentService.getPayment(paymentId);
    }

    @PostMapping("/{paymentId}/refund")
    public PaymentResponse refundPayment(
            @PathVariable Long paymentId,
            @Valid @RequestBody RefundRequest request) {
        return paymentService.refundPayment(paymentId, request);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> paymentWebhook(
            @RequestBody byte[] payload,
            @RequestHeader("X-Payment-Signature") String signature) {
        webhookVerifier.verify(payload, signature);
        PaymentWebhookRequest request;
        try {
            request = objectMapper.readValue(payload, PaymentWebhookRequest.class);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Invalid payment webhook payload", exception);
        }
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new IllegalArgumentException(
                    violation.getPropertyPath() + ": " + violation.getMessage());
        }
        paymentService.processGatewayCallback(request);
        return ResponseEntity.noContent().build();
    }
}
