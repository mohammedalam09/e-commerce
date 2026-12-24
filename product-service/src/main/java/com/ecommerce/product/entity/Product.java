package com.ecommerce.product.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.ecommerce.product.cdc.InventoryCdcValue;
import com.fasterxml.jackson.databind.JsonNode;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Document(collection = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

	@Id
	private UUID id;

	@Indexed(unique = true)
	private String sku;

	private String brand;

	private String color;

	private String size;

	private BigDecimal price;

	private String currency;

	private int availableQuantity;

	private boolean active;

	private Instant createdAt;

	private Instant updatedAt;

	public static Product fromCdc(JsonNode row) {
		Product product = new Product();
		product.id = InventoryCdcValue.uuid(row, "id");
		product.sku = InventoryCdcValue.requiredText(row, "sku");
		product.brand = InventoryCdcValue.nullableText(row, "brand");
		product.color = InventoryCdcValue.nullableText(row, "color");
		product.size = InventoryCdcValue.nullableText(row, "size");
		product.price = InventoryCdcValue.decimal(row, "price");
		product.currency = InventoryCdcValue.requiredText(row, "currency");
		product.availableQuantity = InventoryCdcValue.integer(row, "available_quantity");
		product.active = InventoryCdcValue.bool(row, "active");
		product.createdAt = InventoryCdcValue.instant(row, "created_at");
		product.updatedAt = InventoryCdcValue.instant(row, "updated_at");
		return product;
	}
}
