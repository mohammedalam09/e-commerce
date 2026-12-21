package com.ecommerce.inventory.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InventoryProductRequest(
		@NotBlank @Size(max = 64) String sku,
		@NotBlank @Size(max = 200) String name,
		@Size(max = 2000) String description,
		@Size(max = 120) String brand,
		@Size(max = 80) String color,
		@Size(max = 80) String size,
		@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
		@NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
		@Min(0) int initialQuantity) {
}
