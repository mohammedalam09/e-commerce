package com.ecommerce.notification.dto;

import java.math.BigDecimal;

public record OrderCreatedEvent(
        String eventId,
        Long orderId,
        String orderNumber,
        Long customerId,
        String customerEmail,
        String customerPhone,
        BigDecimal totalAmount,
        String currency) {
}
