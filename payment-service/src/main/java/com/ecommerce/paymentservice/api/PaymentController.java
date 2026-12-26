package com.ecommerce.paymentservice.api;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.ecommerce.paymentservice.security.RequestUserContext;
import com.ecommerce.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Validated
public class PaymentController {
	private final PaymentService service;


	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PaymentResponse initiate(
			@RequestHeader(name = "Idempotency-Key", required = false) @Size(max = 128) String key,
			@Valid @RequestBody InitiatePaymentRequest request) {
		return service.initiate(RequestUserContext.current().userId(), key, request);
	}
	@GetMapping
	public List<PaymentResponse> getAll() { return service.getAll(RequestUserContext.current().userId()); }
	@GetMapping("/{paymentId}")
	public PaymentResponse get(@PathVariable UUID paymentId) {
		return service.get(RequestUserContext.current().userId(), paymentId);
	}
}
