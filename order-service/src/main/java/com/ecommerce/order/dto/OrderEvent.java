package com.ecommerce.order.dto;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.order.entity.OrderStatus;

public record OrderEvent(UUID orderId, UUID customerId, OrderStatus status, Instant cartUpdatedAt) {
}
