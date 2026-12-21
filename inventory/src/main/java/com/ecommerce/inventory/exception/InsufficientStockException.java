package com.ecommerce.inventory.exception;

public class InsufficientStockException extends RuntimeException {

	public InsufficientStockException(String productId) {
		super("Insufficient available stock for product " + productId);
	}
}
