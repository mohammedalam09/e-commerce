package com.ecommerce.notification.dto;

import java.time.LocalDateTime;

import com.ecommerce.notification.entity.Notification;
import com.ecommerce.notification.entity.NotificationChannel;
import com.ecommerce.notification.entity.NotificationStatus;

public record NotificationResponse(
        String notificationId,
        String eventType,
        NotificationChannel channel,
        String recipient,
        String subject,
        String message,
        NotificationStatus status,
        boolean read,
        LocalDateTime createdAt,
        LocalDateTime sentAt,
        LocalDateTime readAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getEventType(),
                notification.getChannel(),
                notification.getRecipient(),
                notification.getSubject(),
                notification.getMessage(),
                notification.getNotificationStatus(),
                Boolean.TRUE.equals(notification.getRead()),
                notification.getCreatedAt(),
                notification.getSentAt(),
                notification.getReadAt());
    }
}
