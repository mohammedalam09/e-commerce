package com.ecommerce.cart.exception;

public class ProductServiceUnavailableException extends RuntimeException {

	public ProductServiceUnavailableException() {
		super("Product service returned no product details");
	}

	public ProductServiceUnavailableException(Throwable cause) {
		super("Product service is unavailable", cause);
	}
}
