package com.ecommerce.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentEvent(
        String eventType,
        Long paymentId,
        Long orderId,
        Long refundId,
        BigDecimal amount,
        String status,
        LocalDateTime occurredAt,
        UUID orderReference,
        UUID customerReference,
        String customerEmail,
        String customerPhone,
        String currency) {

    public PaymentEvent(
            String eventType,
            Long paymentId,
            Long orderId,
            Long refundId,
            BigDecimal amount,
            String status,
            LocalDateTime occurredAt) {
        this(eventType, paymentId, orderId, refundId, amount, status, occurredAt, null, null, null, null, null);
    }
}
