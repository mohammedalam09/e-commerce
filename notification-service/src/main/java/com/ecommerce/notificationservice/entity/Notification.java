package com.ecommerce.notificationservice.entity;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {
	@Id @GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(name = "customer_id", nullable = false)
	private UUID customerId;
	@Column(name = "order_id")
	private UUID orderId;
	@Column(name = "event_type", nullable = false, length = 100)
	private String eventType;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
	private NotificationChannel channel;
	@Column(nullable = false, length = 254)
	private String recipient;
	@Column(length = 200)
	private String subject;
	@Column(nullable = false, length = 4000)
	private String message;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
	private NotificationStatus status = NotificationStatus.PENDING;
	@Column(name = "retry_count", nullable = false)
	private int retryCount;
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;
	@Column(name = "sent_at")
	private Instant sentAt;

	public Notification(UUID customerId, String eventType, NotificationChannel channel,
			String recipient, String subject, String message) {
		this.customerId = customerId;
		this.eventType = eventType.trim();
		this.channel = channel;
		this.recipient = recipient;
		this.subject = subject;
		this.message = message;
	}
	public Notification(UUID customerId, UUID orderId, String eventType, NotificationChannel channel,
			String recipient, String subject, String message) {
		this(customerId, eventType, channel, recipient, subject, message);
		this.orderId = orderId;
	}
	@PrePersist
	void initializeTimestamp() { createdAt = Instant.now(); }
}
