package com.ecommerce.order.exception;

public class OrderCannotBeCancelledException extends RuntimeException {

	public OrderCannotBeCancelledException() {
		super("Only confirmed orders can be cancelled");
	}

	public OrderCannotBeCancelledException(String message) {
		super(message);
	}
}
