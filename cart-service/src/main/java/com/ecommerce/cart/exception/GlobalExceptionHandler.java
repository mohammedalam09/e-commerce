package com.ecommerce.cart.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(CartNotFoundException.class)
	ProblemDetail handleCartNotFound(CartNotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler(InvalidCartItemException.class)
	ProblemDetail handleInvalidCartItem(InvalidCartItemException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
	}

	@ExceptionHandler(CheckoutFailedException.class)
	ProblemDetail handleCheckoutFailed(CheckoutFailedException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(ProductServiceUnavailableException.class)
	ProblemDetail handleProductServiceUnavailable(ProductServiceUnavailableException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
	}

	@ExceptionHandler(InventoryServiceUnavailableException.class)
	ProblemDetail handleInventoryServiceUnavailable(InventoryServiceUnavailableException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
	}

	@ExceptionHandler(InsufficientCartStockException.class)
	ProblemDetail handleInsufficientCartStock(InsufficientCartStockException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(RestClientResponseException.class)
	ResponseEntity<ProblemDetail> handleOrderServiceFailure(RestClientResponseException exception) {
		HttpStatus status = switch (exception.getStatusCode().value()) {
			case 404 -> HttpStatus.NOT_FOUND;
			case 409 -> HttpStatus.CONFLICT;
			default -> HttpStatus.SERVICE_UNAVAILABLE;
		};
		String detail = status == HttpStatus.SERVICE_UNAVAILABLE
				? "Order service is unavailable"
				: "Order service rejected the checkout operation";
		return ResponseEntity.status(status)
				.body(ProblemDetail.forStatusAndDetail(status, detail));
	}

	@ExceptionHandler(ResourceAccessException.class)
	ProblemDetail handleOrderServiceUnavailable(ResourceAccessException exception) {
		return ProblemDetail.forStatusAndDetail(
				HttpStatus.SERVICE_UNAVAILABLE,
				"Order service is unavailable");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
		String detail = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.findFirst()
				.orElse("Request validation failed");
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
	}
}
