package com.ecommerce.order.controller;

import java.util.List;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.security.RequestUserContext;
import com.ecommerce.order.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService orderService;

	@PostMapping
	public ResponseEntity<OrderResponse> place(
			@RequestHeader(name = "Idempotency-Key") UUID idempotencyKey,
			@RequestHeader(name = "X-Cart-Updated-At", required = false) Instant cartUpdatedAt,
			@Valid @RequestBody PlaceOrderRequest request) {
		var identity = RequestUserContext.current();
		OrderResponse accepted = orderService.place(
				identity.userId(), identity.email(), idempotencyKey, cartUpdatedAt, request);
		return ResponseEntity.accepted()
				.location(URI.create("/api/orders/" + accepted.id()))
				.body(accepted);
	}

	@GetMapping
	public List<OrderResponse> getAll() {
		return orderService.getAll(RequestUserContext.currentUserId());
	}

	@GetMapping("/{orderId}")
	public OrderResponse getById(
			@PathVariable UUID orderId) {
		return orderService.getById(RequestUserContext.currentUserId(), orderId);
	}

	@PatchMapping("/{orderId}/cancel")
	public ResponseEntity<OrderResponse> cancel(@PathVariable UUID orderId) {
		OrderResponse response = orderService.cancel(RequestUserContext.currentUserId(), orderId);
		return response.status() == com.ecommerce.order.entity.OrderStatus.CANCELLED
				? ResponseEntity.ok(response)
				: ResponseEntity.accepted().body(response);
	}
}
