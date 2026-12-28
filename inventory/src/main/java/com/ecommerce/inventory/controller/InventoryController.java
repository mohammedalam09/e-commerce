package com.ecommerce.inventory.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.inventory.dto.InventoryRequest;
import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.OrderReservationRequest;
import com.ecommerce.inventory.dto.StockReservationRequest;
import com.ecommerce.inventory.dto.StockReservationResponse;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.entity.Inventory;
import com.ecommerce.inventory.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

	private final InventoryService inventoryService;

	public InventoryController(InventoryService inventoryService) {
		this.inventoryService = inventoryService;
	}

	@PostMapping
	public ResponseEntity<Inventory> addStock(@Valid @RequestBody InventoryRequest request) {
		return ResponseEntity.ok(inventoryService.addStock(request));
	}

	@GetMapping("/{productId}")
	public StockResponse getStock(@PathVariable String productId) {
		return inventoryService.getTotalAvailableStock(productId);
	}

	@PutMapping("/{productId}")
	public ResponseEntity<InventoryResponse> updateStock(
			@PathVariable String productId,
			@Valid @RequestBody InventoryRequest request) {
		if (!productId.equals(request.productId())) {
			throw new IllegalArgumentException("productId in the URL must match the request body");
		}
		return ResponseEntity.ok(inventoryService.updateStock(request));
	}

	@PostMapping("/reserve")
	public ResponseEntity<StockReservationResponse> reserveStock(
			@Valid @RequestBody StockReservationRequest request) {
		return ResponseEntity.ok(inventoryService.reserveStock(request));
	}

	@PostMapping("/release")
	public ResponseEntity<Void> releaseStock(@Valid @RequestBody OrderReservationRequest request) {
		inventoryService.releaseStock(request.orderId());
		return ResponseEntity.noContent().build();
	}
}
