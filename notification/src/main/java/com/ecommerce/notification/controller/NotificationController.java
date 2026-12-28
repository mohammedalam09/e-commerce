package com.ecommerce.notification.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.notification.dto.NotificationResponse;
import com.ecommerce.notification.service.NotificationService;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/{customerId}")
    public List<NotificationResponse> getNotifications(@PathVariable @Positive Long customerId) {
        return notificationService.getNotifications(customerId);
    }

    @GetMapping("/customer/{customerId}")
    public List<NotificationResponse> getCustomerNotifications(@PathVariable UUID customerId) {
        return notificationService.getNotifications(customerId);
    }

    @PutMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(@PathVariable String notificationId) {
        return notificationService.markAsRead(notificationId);
    }
}
