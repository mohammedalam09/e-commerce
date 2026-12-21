package com.ecommerce.notificationservice.api;

import java.time.Instant;
import java.util.UUID;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.entity.NotificationChannel;
import com.ecommerce.notificationservice.entity.NotificationStatus;

public record NotificationResponse(UUID id, String eventType, NotificationChannel channel,
		String recipient, String subject, String message, NotificationStatus status,
		int retryCount, Instant createdAt, Instant sentAt) {
	public static NotificationResponse from(Notification n) {
		return new NotificationResponse(n.getId(), n.getEventType(), n.getChannel(), n.getRecipient(),
				n.getSubject(), n.getMessage(), n.getStatus(), n.getRetryCount(), n.getCreatedAt(), n.getSentAt());
	}
}
