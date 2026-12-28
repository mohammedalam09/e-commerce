package com.ecommerce.notification.repository;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecommerce.notification.entity.Notification;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Notification> findAllByCustomerReferenceOrderByCreatedAtDesc(UUID customerId);

    Optional<Notification> findByDeliveryKey(String deliveryKey);
}
