package com.ecommerce.inventory.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.inventory.dto.InventoryProductRequest;
import com.ecommerce.inventory.dto.InventoryProductResponse;
import com.ecommerce.inventory.dto.InventoryProductUpdateRequest;
import com.ecommerce.inventory.dto.StockAdjustmentRequest;
import com.ecommerce.inventory.service.InventoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/inventory/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class InventoryAdminController {

	private final InventoryService inventoryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public InventoryProductResponse create(@Valid @RequestBody InventoryProductRequest request) {
		return inventoryService.createProduct(request);
	}

	@GetMapping
	public List<InventoryProductResponse> getAll() {
		return inventoryService.getProducts();
	}

	@GetMapping("/{productId}")
	public InventoryProductResponse getById(@PathVariable UUID productId) {
		return inventoryService.getProduct(productId);
	}

	@PutMapping("/{productId}")
	public InventoryProductResponse update(
			@PathVariable UUID productId,
			@Valid @RequestBody InventoryProductUpdateRequest request) {
		return inventoryService.updateProduct(productId, request);
	}

	@PatchMapping("/{productId}/stock")
	public InventoryProductResponse adjustStock(
			@PathVariable UUID productId,
			@Valid @RequestBody StockAdjustmentRequest request) {
		return inventoryService.adjustStock(productId, request);
	}

	@DeleteMapping("/{productId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable UUID productId) {
		inventoryService.deleteProduct(productId);
	}
}
