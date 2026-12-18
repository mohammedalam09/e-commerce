package com.ecommerce.user.exception;

public class AddressNotFoundException extends RuntimeException {

	public AddressNotFoundException() {
		super("Address not found");
	}
}
