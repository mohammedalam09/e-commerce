package com.ecommerce.payment.dto;

import com.ecommerce.payment.entity.PaymentStatus;
import com.ecommerce.payment.entity.RefundStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentWebhookRequest(
        @NotNull @Positive Long paymentId,
        String eventType,
        String gatewayReference,
        String gatewayTransactionId,
        PaymentStatus status,
        Long refundId,
        RefundStatus refundStatus,
        String gatewayRefundReference,
        String message) {
}
