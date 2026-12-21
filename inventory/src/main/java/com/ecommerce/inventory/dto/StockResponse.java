package com.ecommerce.inventory.dto;

public record StockResponse(String productId, Long availableQuantity) {
}
