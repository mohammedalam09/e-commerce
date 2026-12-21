package com.ecommerce.order.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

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
	@ResponseStatus(HttpStatus.CREATED)
	public OrderResponse place(@Valid @RequestBody PlaceOrderRequest request) {
		var identity = RequestUserContext.current();
		return orderService.place(identity.userId(), identity.email(), request);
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
	public OrderResponse cancel(@PathVariable UUID orderId) {
		return orderService.cancel(RequestUserContext.currentUserId(), orderId);
	}
}
