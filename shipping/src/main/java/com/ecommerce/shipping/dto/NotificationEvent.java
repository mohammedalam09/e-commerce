package com.ecommerce.shipping.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationEvent(
        String eventId,
        String eventType,
        UUID orderId,
        UUID customerId,
        String customerEmail,
        String customerPhone,
        String subject,
        String message,
        Instant occurredAt) {
}
