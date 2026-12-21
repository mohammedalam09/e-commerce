package com.ecommerce.inventory.dto;

import java.time.LocalDateTime;

import com.ecommerce.inventory.entity.Inventory;

public record InventoryResponse(
		String productId,
		Long sellerId,
		Long warehouseId,
		Integer availableQuantity,
		Integer reservedQuantity,
		LocalDateTime updatedAt) {

	public static InventoryResponse from(Inventory inventory) {
		return new InventoryResponse(
				inventory.getProductId(),
				inventory.getSellerId(),
				inventory.getWarehouseId(),
				inventory.getAvailableQuantity(),
				inventory.getReservedQuantity(),
				inventory.getUpdatedAt());
	}
}
