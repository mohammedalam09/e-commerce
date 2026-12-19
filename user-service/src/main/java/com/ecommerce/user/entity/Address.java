package com.ecommerce.user.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_address")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(nullable = false, length = 50)
	private String label;

	@Column(name = "recipient_name", nullable = false, length = 150)
	private String recipientName;

	@Column(name = "phone_number", nullable = false, length = 30)
	private String phoneNumber;

	@Column(name = "address_line_1", nullable = false, length = 255)
	private String addressLine1;

	@Column(name = "address_line_2", length = 255)
	private String addressLine2;

	@Column(nullable = false, length = 100)
	private String city;

	@Column(name = "state_province", nullable = false, length = 100)
	private String stateProvince;

	@Column(name = "postal_code", nullable = false, length = 20)
	private String postalCode;

	@Column(nullable = false, length = 100)
	private String country;

	@Column(name = "default_address", nullable = false)
	private boolean defaultAddress;

	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@Column(nullable = false)
	private Instant updatedAt;

	public Address(User user) {
		this.user = user;
	}

	public void updateDetails(
			String label,
			String recipientName,
			String phoneNumber,
			String addressLine1,
			String addressLine2,
			String city,
			String stateProvince,
			String postalCode,
			String country,
			boolean defaultAddress) {
		this.label = label;
		this.recipientName = recipientName;
		this.phoneNumber = phoneNumber;
		this.addressLine1 = addressLine1;
		this.addressLine2 = addressLine2;
		this.city = city;
		this.stateProvince = stateProvince;
		this.postalCode = postalCode;
		this.country = country;
		this.defaultAddress = defaultAddress;
	}

	public void setDefaultAddress(boolean defaultAddress) {
		this.defaultAddress = defaultAddress;
	}

	public void patchDetails(
			String label,
			String recipientName,
			String phoneNumber,
			String addressLine1,
			String addressLine2,
			String city,
			String stateProvince,
			String postalCode,
			String country,
			Boolean defaultAddress) {
		if (label != null) {
			this.label = label;
		}
		if (recipientName != null) {
			this.recipientName = recipientName;
		}
		if (phoneNumber != null) {
			this.phoneNumber = phoneNumber;
		}
		if (addressLine1 != null) {
			this.addressLine1 = addressLine1;
		}
		if (addressLine2 != null) {
			this.addressLine2 = addressLine2.isBlank() ? null : addressLine2;
		}
		if (city != null) {
			this.city = city;
		}
		if (stateProvince != null) {
			this.stateProvince = stateProvince;
		}
		if (postalCode != null) {
			this.postalCode = postalCode;
		}
		if (country != null) {
			this.country = country;
		}
		if (defaultAddress != null) {
			this.defaultAddress = defaultAddress;
		}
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
}
