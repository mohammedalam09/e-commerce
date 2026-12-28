package com.ecommerce.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentCommand(
        UUID orderId,
        UUID customerId,
        String customerEmail,
        String customerPhone,
        BigDecimal amount,
        String currency,
        String paymentMethod,
        String idempotencyKey) {
}
