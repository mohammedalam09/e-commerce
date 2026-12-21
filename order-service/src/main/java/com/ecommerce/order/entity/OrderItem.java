package com.ecommerce.order.entity;

import java.util.UUID;

public record OrderItem(UUID productId, int quantity) {
}
