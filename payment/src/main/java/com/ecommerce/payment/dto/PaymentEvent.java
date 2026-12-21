package com.ecommerce.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentEvent(
        String eventType,
        Long paymentId,
        Long orderId,
        Long refundId,
        BigDecimal amount,
        String status,
        LocalDateTime occurredAt) {
}
