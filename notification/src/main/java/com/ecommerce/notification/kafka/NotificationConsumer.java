package com.ecommerce.notification.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.notification.dto.OrderCreatedEvent;
import com.ecommerce.notification.dto.InterServiceNotificationEvent;
import com.ecommerce.notification.service.NotificationService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public NotificationConsumer(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${notification.kafka.order-created-topic}")
    public void consumeOrderCreatedEvent(String json) throws JacksonException {
        notificationService.consumeOrderCreatedEvent(objectMapper.readValue(json, OrderCreatedEvent.class));
    }

    @KafkaListener(topics = "${notification.kafka.events-topic}")
    public void consumeInterServiceEvent(String json) throws JacksonException {
        notificationService.consumeNotificationEvent(
                objectMapper.readValue(json, InterServiceNotificationEvent.class));
    }
}
