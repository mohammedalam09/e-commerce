package com.ecommerce.paymentservice.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(
		name = "uk_payment_customer_idempotency", columnNames = {"customer_id", "idempotency_key"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {
	@Id @GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(name = "order_id", nullable = false)
	private UUID orderId;
	@Column(name = "customer_id", nullable = false)
	private UUID customerId;
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;
	@Enumerated(EnumType.STRING) @Column(name = "payment_method", nullable = false, length = 30)
	private PaymentMethod paymentMethod;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
	private PaymentStatus status = PaymentStatus.INITIATED;
	@Column(name = "idempotency_key", length = 128)
	private String idempotencyKey;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public Payment(UUID orderId, UUID customerId, BigDecimal amount, PaymentMethod method, String key) {
		this.orderId = orderId;
		this.customerId = customerId;
		this.amount = amount;
		this.paymentMethod = method;
		this.idempotencyKey = key;
	}

	@PrePersist
	void initializeTimestamps() { createdAt = updatedAt = Instant.now(); }
}
