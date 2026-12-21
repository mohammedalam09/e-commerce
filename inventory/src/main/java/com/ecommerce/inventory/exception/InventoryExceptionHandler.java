package com.ecommerce.inventory.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class InventoryExceptionHandler {

	@ExceptionHandler(InventoryNotFoundException.class)
	ProblemDetail handleInventoryNotFound(InventoryNotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler(ReservationNotFoundException.class)
	ProblemDetail handleReservationNotFound(ReservationNotFoundException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
	}

	@ExceptionHandler({InsufficientStockException.class, InvalidReservationStateException.class})
	ProblemDetail handleConflict(RuntimeException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail handleDataIntegrityViolation() {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Inventory data conflicts with an existing record");
	}

	@ExceptionHandler(IllegalArgumentException.class)
	ProblemDetail handleInvalidRequest(IllegalArgumentException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
	}
}
