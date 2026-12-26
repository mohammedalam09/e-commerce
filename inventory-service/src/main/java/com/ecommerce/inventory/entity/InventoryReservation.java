package com.ecommerce.inventory.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "inventory_reservations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryReservation implements Persistable<UUID> {

	@Id
	@Column(name = "order_id")
	private UUID orderId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ReservationStatus status = ReservationStatus.RESERVED;

	@OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true,
			fetch = FetchType.LAZY)
	private List<InventoryReservationItem> items = new ArrayList<>();

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Transient
	private boolean newEntity = true;

	public InventoryReservation(UUID orderId) {
		this.orderId = orderId;
	}

	@Override
	public UUID getId() {
		return orderId;
	}

	public void addItem(InventoryProduct product, int quantity) {
		items.add(new InventoryReservationItem(
				this,
				product.getId(),
				quantity,
				product.getSku(),
				product.getPrice(),
				product.getCurrency()));
	}

	public boolean hasSameItems(java.util.Map<UUID, Integer> requestedItems) {
		if (items.size() != requestedItems.size()) {
			return false;
		}
		return items.stream().allMatch(item ->
				requestedItems.get(item.getProductId()) != null
						&& requestedItems.get(item.getProductId()) == item.getQuantity());
	}

	public void release() {
		status = ReservationStatus.RELEASED;
	}

	public void fulfill() {
		status = ReservationStatus.FULFILLED;
	}

	public void restock() {
		status = ReservationStatus.RESTOCKED;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	@PostPersist
	@PostLoad
	void markNotNew() {
		newEntity = false;
	}

	@Override
	public boolean isNew() {
		return newEntity;
	}
}
