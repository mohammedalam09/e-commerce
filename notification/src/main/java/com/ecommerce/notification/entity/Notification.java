package com.ecommerce.notification.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import lombok.Data;

@Document(collection = "notifications")
@Data
public class Notification {

    @Id
    private String id;

    @Indexed
    private Long customerId;

    @Indexed
    private UUID customerReference;

    private String eventType;

    @Indexed(unique = true, sparse = true)
    private String deliveryKey;

    private NotificationChannel channel;

    private String recipient;

    private String subject;

    private String message;

    private NotificationStatus notificationStatus;

    private Integer retryCount;

    private Boolean read;

    private LocalDateTime readAt;

    private String lastError;

    private LocalDateTime createdAt;

    private LocalDateTime sentAt;
}
