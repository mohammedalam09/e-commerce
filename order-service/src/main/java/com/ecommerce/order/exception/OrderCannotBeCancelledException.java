package com.ecommerce.order.exception;

public class OrderCannotBeCancelledException extends RuntimeException {

	public OrderCannotBeCancelledException() {
		super("Only pending orders can be cancelled");
	}
}
