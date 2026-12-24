package com.ecommerce.product.controller;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@GetMapping
	public Page<ProductResponse> getAll(
			@RequestParam(required = false) String brand,
			@RequestParam(required = false) String color,
			@RequestParam(required = false) String size,
			@RequestParam(defaultValue = "false") boolean availableOnly,
			@PageableDefault(size = 20, sort = "sku") Pageable pageable) {
		return productService.getAll(brand, color, size, availableOnly, pageable);
	}

	@GetMapping("/{productId}")
	public ProductResponse getById(@PathVariable UUID productId) {
		return productService.getById(productId);
	}
}
