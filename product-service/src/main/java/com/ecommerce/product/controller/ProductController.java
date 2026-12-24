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

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.service.ProductService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

	private final ProductService productService;

	@Parameters({
			@Parameter(name = "page", in = ParameterIn.QUERY, description = "Zero-based page index",
					schema = @Schema(type = "integer", defaultValue = "0", minimum = "0")),
			@Parameter(name = "size", in = ParameterIn.QUERY, description = "Maximum results per page",
					schema = @Schema(type = "integer", defaultValue = "20", minimum = "1", maximum = "100")),
			@Parameter(name = "sort", in = ParameterIn.QUERY, description = "Sort property and direction",
					array = @ArraySchema(schema = @Schema(type = "string", example = "sku,asc")))
	})
	@GetMapping
	public Page<ProductResponse> getAll(
			@RequestParam(required = false) String brand,
			@RequestParam(required = false) String color,
			@Parameter(description = "Filter by product size, for example M")
			@RequestParam(name = "productSize", required = false) String productSize,
			@RequestParam(defaultValue = "false") boolean availableOnly,
			@Parameter(hidden = true) @PageableDefault(size = 20, sort = "sku") Pageable pageable) {
		return productService.getAll(brand, color, productSize, availableOnly, pageable);
	}

	@GetMapping("/{productId}")
	public ProductResponse getById(@PathVariable UUID productId) {
		return productService.getById(productId);
	}
}
