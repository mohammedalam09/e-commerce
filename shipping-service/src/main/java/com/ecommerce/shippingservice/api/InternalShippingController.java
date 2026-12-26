package com.ecommerce.shippingservice.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.shippingservice.service.ShippingService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/shipping/orders")
@RequiredArgsConstructor
@Hidden
public class InternalShippingController {
	private final ShippingService service;

	public record CreateOrderShipmentRequest(@NotNull UUID customerId,
			@NotNull @Valid CreateShipmentRequest destination) {}

	@PostMapping("/{orderId}/shipment")
	public ShipmentResponse create(@PathVariable UUID orderId,
			@Valid @RequestBody CreateOrderShipmentRequest request) {
		if (!orderId.equals(request.destination().orderId()))
			throw new IllegalArgumentException("Order ID mismatch");
		return service.createForOrder(request.customerId(), request.destination());
	}

	@PostMapping("/{orderId}/cancel")
	public void cancel(@PathVariable UUID orderId) { service.cancelForOrder(orderId); }
}
