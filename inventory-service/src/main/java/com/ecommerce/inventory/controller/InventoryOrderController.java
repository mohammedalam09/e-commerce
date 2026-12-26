package com.ecommerce.inventory.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.service.InventoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/inventory/reservations")
@RequiredArgsConstructor
@Hidden
public class InventoryOrderController {

	private final InventoryService inventoryService;

	@PostMapping
	public ReservationResponse reserve(@Valid @RequestBody ReservationRequest request) {
		return inventoryService.reserve(request);
	}

	@PostMapping("/{orderId}/release")
	public ReservationResponse release(@PathVariable UUID orderId) {
		return inventoryService.release(orderId);
	}

	@PostMapping("/{orderId}/fulfill")
	public ReservationResponse fulfill(@PathVariable UUID orderId) {
		return inventoryService.fulfill(orderId);
	}

	@PostMapping("/{orderId}/restock")
	public ReservationResponse restock(@PathVariable UUID orderId) {
		return inventoryService.restock(orderId);
	}

	@PostMapping("/{orderId}/compensate")
	public ReservationResponse compensate(@PathVariable UUID orderId) {
		return inventoryService.compensate(orderId);
	}
}
