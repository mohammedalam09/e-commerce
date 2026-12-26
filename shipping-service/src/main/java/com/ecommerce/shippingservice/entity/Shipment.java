package com.ecommerce.shippingservice.entity;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "shipments", uniqueConstraints = @UniqueConstraint(
		name = "uk_shipments_order_id", columnNames = "order_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment {
	@Id @GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(name = "order_id", nullable = false)
	private UUID orderId;
	@Column(name = "customer_id", nullable = false)
	private UUID customerId;
	@Column(name = "recipient_name", nullable = false, length = 120)
	private String recipientName;
	@Column(name = "phone_number", nullable = false, length = 32)
	private String phoneNumber;
	@Column(name = "address_line1", nullable = false, length = 255)
	private String addressLine1;
	@Column(nullable = false, length = 120)
	private String city;
	@Column(nullable = false, length = 120)
	private String state;
	@Column(nullable = false, length = 120)
	private String country;
	@Column(name = "postal_code", nullable = false, length = 24)
	private String postalCode;
	@Column(name = "tracking_number", length = 128)
	private String trackingNumber;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
	private ShipmentStatus status = ShipmentStatus.SHIPMENT_CREATED;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public Shipment(UUID orderId, UUID customerId, String recipientName, String phoneNumber,
			String addressLine1, String city, String state, String country, String postalCode) {
		this.orderId = orderId;
		this.customerId = customerId;
		this.recipientName = recipientName.trim();
		this.phoneNumber = phoneNumber.trim();
		this.addressLine1 = addressLine1.trim();
		this.city = city.trim();
		this.state = state.trim();
		this.country = country.trim();
		this.postalCode = postalCode.trim();
	}

	public void updateStatus(ShipmentStatus next) {
		if (!status.canTransitionTo(next)) throw new IllegalStateException("Invalid shipment status transition");
		status = next;
		updatedAt = Instant.now();
	}

	public void cancel() {
		if (status == ShipmentStatus.CANCELLED) return;
		if (status != ShipmentStatus.SHIPMENT_CREATED && status != ShipmentStatus.PICKUP_SCHEDULED)
			throw new IllegalStateException("Shipment can no longer be cancelled");
		status = ShipmentStatus.CANCELLED;
		updatedAt = Instant.now();
	}

	@PrePersist
	void initializeTimestamps() { createdAt = updatedAt = Instant.now(); }
}
