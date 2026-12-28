package com.ecommerce.order.exception;

public class MissingDeliveryAddressException extends RuntimeException {

	public MissingDeliveryAddressException() {
		super("Customer must set a default delivery address before placing an order");
	}
}
