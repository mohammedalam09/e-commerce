package com.ecommerce.inventory.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
@Table(name = "inventory_reservation_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryReservationItem {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private InventoryReservation reservation;

	@Column(name = "product_id", nullable = false)
	private UUID productId;

	@Column(nullable = false)
	private int quantity;

	@Column(length = 64)
	private String sku;

	@Column(name = "unit_price", precision = 12, scale = 2)
	private BigDecimal unitPrice;

	@Column(length = 3)
	private String currency;

	InventoryReservationItem(
			InventoryReservation reservation,
			UUID productId,
			int quantity,
			String sku,
			BigDecimal unitPrice,
			String currency) {
		this.reservation = reservation;
		this.productId = productId;
		this.quantity = quantity;
		this.sku = sku;
		this.unitPrice = unitPrice;
		this.currency = currency;
	}
}
