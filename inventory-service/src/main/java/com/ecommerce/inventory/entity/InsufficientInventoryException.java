package com.ecommerce.inventory.entity;

public class InsufficientInventoryException extends RuntimeException {

	public InsufficientInventoryException() {
		super("Product is inactive or does not have enough available inventory");
	}
}
