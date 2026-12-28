package com.ecommerce.cart.exception;

public class InventoryServiceUnavailableException extends RuntimeException {

	public InventoryServiceUnavailableException() {
		super("Inventory service returned an empty response");
	}

	public InventoryServiceUnavailableException(Throwable cause) {
		super("Inventory service is unavailable", cause);
	}
}
