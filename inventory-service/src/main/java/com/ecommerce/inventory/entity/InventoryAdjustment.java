package com.ecommerce.inventory.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "inventory_adjustments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryAdjustment {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(optional = false)
	@JoinColumn(name = "product_id", nullable = false)
	private InventoryProduct product;

	@Column(name = "quantity_delta", nullable = false)
	private int quantityDelta;

	@Column(nullable = false, length = 500)
	private String reason;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	public InventoryAdjustment(InventoryProduct product, int quantityDelta, String reason) {
		this.product = product;
		this.quantityDelta = quantityDelta;
		this.reason = reason.trim();
		this.createdAt = Instant.now();
	}
}
