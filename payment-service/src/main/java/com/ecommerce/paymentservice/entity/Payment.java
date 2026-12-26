package com.ecommerce.paymentservice.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "payments", uniqueConstraints = {
		@UniqueConstraint(name = "uk_payment_customer_idempotency",
				columnNames = {"customer_id", "idempotency_key"}),
		@UniqueConstraint(name = "uk_payments_saga_order_id", columnNames = "saga_order_id")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {
	@Id @GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(name = "order_id", nullable = false)
	private UUID orderId;
	@Column(name = "saga_order_id")
	private UUID sagaOrderId;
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
	@Column(name = "currency", nullable = false, length = 3)
	private String currency = "USD";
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

	public Payment(UUID orderId, UUID customerId, BigDecimal amount, PaymentMethod method,
			String currency, String idempotencyKey) {
		this(orderId, customerId, amount, method, idempotencyKey);
		this.currency = currency;
		this.sagaOrderId = orderId;
	}

	public void bindToSaga(UUID sagaId) {
		if (sagaOrderId != null && !sagaOrderId.equals(sagaId))
			throw new IllegalStateException("Payment is already attached to another checkout saga");
		sagaOrderId = sagaId;
	}

	public void authorize(boolean declined) {
		if (status == PaymentStatus.AUTHORIZED || status == PaymentStatus.CAPTURED
				|| status == PaymentStatus.SUCCESS || status == PaymentStatus.FAILED
				|| status == PaymentStatus.DECLINED || status == PaymentStatus.VOIDED
				|| status == PaymentStatus.REFUNDED) return;
		status = declined ? PaymentStatus.DECLINED : PaymentStatus.AUTHORIZED;
		updatedAt = Instant.now();
	}

	public void capture() {
		if (status == PaymentStatus.CAPTURED || status == PaymentStatus.SUCCESS) return;
		if (status != PaymentStatus.AUTHORIZED) throw new IllegalStateException("Payment is not authorized");
		status = PaymentStatus.CAPTURED;
		updatedAt = Instant.now();
	}

	public void compensate() {
		if (status == PaymentStatus.VOIDED || status == PaymentStatus.REFUNDED) return;
		if (status == PaymentStatus.AUTHORIZED || status == PaymentStatus.DECLINED
				|| status == PaymentStatus.INITIATED || status == PaymentStatus.PENDING
				|| status == PaymentStatus.FAILED)
			status = PaymentStatus.VOIDED;
		else if (status == PaymentStatus.CAPTURED || status == PaymentStatus.SUCCESS)
			status = PaymentStatus.REFUNDED;
		else throw new IllegalStateException("Payment cannot be compensated from its current state");
		updatedAt = Instant.now();
	}

	@PrePersist
	void initializeTimestamps() { createdAt = updatedAt = Instant.now(); }
}
