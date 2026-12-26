package com.ecommerce.paymentservice.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.paymentservice.service.PaymentService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/payments/orders")
@RequiredArgsConstructor
@Hidden
public class InternalPaymentController {
	private final PaymentService service;

	@PostMapping("/{orderId}/authorize")
	public PaymentResponse authorize(@PathVariable UUID orderId, @Valid @RequestBody AuthorizePaymentRequest request) {
		return service.authorize(orderId, request);
	}

	@PostMapping("/{orderId}/capture")
	public PaymentResponse capture(@PathVariable UUID orderId) { return service.capture(orderId); }

	@PostMapping("/{orderId}/compensate")
	public PaymentResponse compensate(@PathVariable UUID orderId) { return service.compensate(orderId); }
}
