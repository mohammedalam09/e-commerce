package com.ecommerce.inventory.controller;

import java.net.URI;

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
import com.ecommerce.inventory.service.InventoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

	private final InventoryService inventoryService;

	@PostMapping
	public ResponseEntity<InventoryResponse> addStock(@Valid @RequestBody InventoryRequest request) {
		InventoryResponse response = InventoryResponse.from(inventoryService.addStock(request));
		return ResponseEntity.created(URI.create("/inventory/" + response.productId())).body(response);
	}

	@GetMapping("/{productId}")
	public StockResponse getStock(@PathVariable String productId) {
		return new StockResponse(productId, inventoryService.getAvailableStock(productId));
	}

	@PutMapping("/{productId}")
	public InventoryResponse updateStock(
			@PathVariable String productId,
			@Valid @RequestBody InventoryRequest request) {
		if (!productId.equals(request.productId())) {
			throw new IllegalArgumentException("productId in the URL must match the request body");
		}
		return InventoryResponse.from(inventoryService.updateStock(request));
	}

	@PostMapping("/reserve")
	public ResponseEntity<StockReservationResponse> reserveStock(
			@Valid @RequestBody StockReservationRequest request) {
		StockReservationResponse response = StockReservationResponse.from(inventoryService.reserveStock(request));
		return ResponseEntity.ok(response);
	}

	@PostMapping("/release")
	public ResponseEntity<Void> releaseStock(@Valid @RequestBody OrderReservationRequest request) {
		inventoryService.releaseStock(request.orderId());
		return ResponseEntity.noContent().build();
	}
}
