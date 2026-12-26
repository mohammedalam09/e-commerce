package com.ecommerce.order.client;

import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "INVENTORY-SERVICE")
public interface InventoryClient {

	@PostMapping("/internal/inventory/reservations/{orderId}/release")
	void release(
			@RequestHeader("X-Service-Token") String serviceToken,
			@PathVariable UUID orderId);

	@PostMapping("/internal/inventory/reservations/{orderId}/fulfill")
	void fulfill(@RequestHeader("X-Service-Token") String serviceToken, @PathVariable UUID orderId);

	@PostMapping("/internal/inventory/reservations/{orderId}/compensate")
	void compensate(@RequestHeader("X-Service-Token") String serviceToken, @PathVariable UUID orderId);
}
