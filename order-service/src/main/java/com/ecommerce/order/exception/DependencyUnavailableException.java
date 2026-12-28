package com.ecommerce.order.exception;

public class DependencyUnavailableException extends RuntimeException {

	public DependencyUnavailableException(String serviceName, Throwable cause) {
		super(serviceName + " is unavailable", cause);
	}
}
