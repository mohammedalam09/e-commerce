package com.ecommerce.inventory.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "inventory_products")
@Data
public class InventoryProduct {

	@Id
	private UUID id;

	@Column(name = "product_id", nullable = false, unique = true)
	private String productId;

	@Column(nullable = false, unique = true)
	private String sku;

	private String brand;

	private String color;

	private String size;

	@Column(nullable = false, precision = 19, scale = 4)
	private BigDecimal price;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(nullable = false)
	private Boolean active;

	@Column(name = "available_quantity", nullable = false)
	private Integer availableQuantity;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = now;
		}
		updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}
}
