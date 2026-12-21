package com.ecommerce.notification.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecommerce.notification.entity.NotificationChannel;
import com.ecommerce.notification.entity.NotificationTemplate;

public interface NotificationTemplateRepository extends MongoRepository<NotificationTemplate, String> {

    Optional<NotificationTemplate> findFirstByEventTypeAndChannelAndActiveTrue(
            String eventType, NotificationChannel channel);
}
