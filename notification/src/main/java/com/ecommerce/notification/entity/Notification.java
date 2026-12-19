package com.ecommerce.notification.entity;

import java.time.LocalDateTime;

import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import lombok.Data;
@Document(collection = "notifications")
@Data
public class Notification {
@Id
    private String id;

    private Long customerId;

    private String eventType;

    private NotificationChannel channel;

    private String recipient;

    private String subject;

    private String message;

    private NotificationStatus notificationStatus;

    private Integer retryCount;

    private LocalDateTime createdAt;

    private LocalDateTime sentAt;
}
