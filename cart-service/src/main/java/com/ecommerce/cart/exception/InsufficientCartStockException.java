package com.ecommerce.cart.exception;

public class InsufficientCartStockException extends RuntimeException {

	public InsufficientCartStockException(String productId, int requested, long available) {
		super("Insufficient stock for product " + productId
				+ ": requested " + requested + ", available " + available);
	}
}
