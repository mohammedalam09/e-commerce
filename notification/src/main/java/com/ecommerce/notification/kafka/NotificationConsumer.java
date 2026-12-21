package com.ecommerce.notification.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.notification.dto.OrderCreatedEvent;
import com.ecommerce.notification.service.NotificationService;

@Component
public class NotificationConsumer {

    private final NotificationService notificationService;

    public NotificationConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${notification.kafka.order-created-topic}")
    public void consumeOrderCreatedEvent(OrderCreatedEvent event) {
        notificationService.consumeOrderCreatedEvent(event);
    }
}
