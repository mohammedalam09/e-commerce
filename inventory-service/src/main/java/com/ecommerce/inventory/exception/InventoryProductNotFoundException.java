package com.ecommerce.inventory.exception;

public class InventoryProductNotFoundException extends RuntimeException {

	public InventoryProductNotFoundException() {
		super("Inventory product not found");
	}
}
