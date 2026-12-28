package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductDetails(UUID id, String sku, BigDecimal price, String currency) {
}
