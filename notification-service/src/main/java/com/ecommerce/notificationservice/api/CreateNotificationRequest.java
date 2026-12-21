package com.ecommerce.notificationservice.api;

import com.ecommerce.notificationservice.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateNotificationRequest(
		@NotBlank @Size(max = 100) String eventType,
		@NotNull NotificationChannel channel,
		@Size(max = 200) String subject,
		@NotBlank @Size(max = 4000) String message) {}
