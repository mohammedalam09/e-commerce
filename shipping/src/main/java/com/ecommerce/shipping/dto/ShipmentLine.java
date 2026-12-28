package com.ecommerce.shipping.dto;

import java.util.UUID;

public record ShipmentLine(UUID productId, int quantity) {
}
