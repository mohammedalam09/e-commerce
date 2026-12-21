package com.ecommerce.notification.entity;

import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import lombok.Data;

@Document(collection = "notification_templates")
@Data
public class NotificationTemplate {

    @Id
    private String id;

    private String templateName;

    private String eventType;

    private NotificationChannel channel;

    private String subjectTemplate;

    private String bodyTemplate;

    private Boolean active;
}
