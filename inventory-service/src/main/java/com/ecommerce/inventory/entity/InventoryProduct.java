package com.ecommerce.inventory.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.ecommerce.inventory.dto.InventoryProductRequest;
import com.ecommerce.inventory.dto.InventoryProductUpdateRequest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "inventory_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryProduct {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, length = 64)
	private String sku;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(length = 2000)
	private String description;

	@Column(length = 120)
	private String brand;

	@Column(length = 80)
	private String color;

	@Column(length = 80)
	private String size;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(nullable = false)
	private int availableQuantity;

	@Column(nullable = false)
	private int reservedQuantity;

	@Column(nullable = false)
	private boolean active = true;

	@Version
	private long version;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	public InventoryProduct(InventoryProductRequest request) {
		updateDetails(request);
		availableQuantity = request.initialQuantity();
	}

	public void updateDetails(InventoryProductRequest request) {
		updateDetails(
				request.sku(), request.name(), request.description(), request.brand(),
				request.color(), request.size(), request.price(), request.currency());
	}

	public void updateDetails(InventoryProductUpdateRequest request) {
		updateDetails(
				request.sku(), request.name(), request.description(), request.brand(),
				request.color(), request.size(), request.price(), request.currency());
	}

	public void adjustAvailableQuantity(int delta) {
		int updatedQuantity = Math.addExact(availableQuantity, delta);
		if (updatedQuantity < 0) {
			throw new IllegalArgumentException("Available quantity cannot become negative");
		}
		Math.addExact(updatedQuantity, reservedQuantity);
		availableQuantity = updatedQuantity;
	}

	public void reserve(int quantity) {
		if (!active || availableQuantity < quantity) {
			throw new InsufficientInventoryException();
		}
		availableQuantity -= quantity;
		reservedQuantity = Math.addExact(reservedQuantity, quantity);
	}

	public void release(int quantity) {
		if (reservedQuantity < quantity) {
			throw new IllegalStateException("Reserved inventory is inconsistent");
		}
		reservedQuantity -= quantity;
		availableQuantity = Math.addExact(availableQuantity, quantity);
	}

	public void fulfill(int quantity) {
		if (reservedQuantity < quantity) {
			throw new IllegalStateException("Reserved inventory is inconsistent");
		}
		reservedQuantity -= quantity;
	}

	public void deactivate() {
		active = false;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	private static String normalize(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private void updateDetails(
			String sku,
			String name,
			String description,
			String brand,
			String color,
			String size,
			BigDecimal price,
			String currency) {
		this.sku = sku.trim();
		this.name = name.trim();
		this.description = description == null ? null : description.trim();
		this.brand = normalize(brand);
		this.color = normalize(color);
		this.size = normalize(size);
		this.price = price;
		this.currency = currency;
	}
}
