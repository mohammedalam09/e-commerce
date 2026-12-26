package com.ecommerce.notificationservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ecommerce.notificationservice.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
	List<Notification> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
	Optional<Notification> findByIdAndCustomerId(UUID id, UUID customerId);
	Optional<Notification> findByOrderId(UUID orderId);
}
