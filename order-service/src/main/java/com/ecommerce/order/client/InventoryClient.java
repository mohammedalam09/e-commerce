package com.ecommerce.order.client;

import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.ecommerce.order.dto.InventoryReservationRequest;
import com.ecommerce.order.dto.InventoryReservationResponse;

@FeignClient(name = "INVENTORY-SERVICE")
public interface InventoryClient {

	@PostMapping("/internal/inventory/reservations")
	InventoryReservationResponse reserve(
			@RequestHeader("X-Service-Token") String serviceToken,
			@RequestBody InventoryReservationRequest request);

	@PostMapping("/internal/inventory/reservations/{orderId}/release")
	InventoryReservationResponse release(
			@RequestHeader("X-Service-Token") String serviceToken,
			@PathVariable UUID orderId);
}
