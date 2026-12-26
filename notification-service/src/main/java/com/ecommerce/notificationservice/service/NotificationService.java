package com.ecommerce.notificationservice.service;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.ecommerce.notificationservice.api.CreateNotificationRequest;
import com.ecommerce.notificationservice.api.NotificationResponse;
import com.ecommerce.notificationservice.entity.Notification;
import com.ecommerce.notificationservice.entity.NotificationChannel;
import com.ecommerce.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {
	private final NotificationRepository repository;

	@Transactional
	public NotificationResponse enqueueOrder(UUID customerId, String email, UUID orderId) {
		Notification existing = repository.findByOrderId(orderId).orElse(null);
		if (existing != null) {
			if (!existing.getCustomerId().equals(customerId))
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Order notification belongs to another customer");
			return NotificationResponse.from(existing);
		}
		return NotificationResponse.from(repository.save(new Notification(customerId, orderId,
				"ORDER_CONFIRMED", NotificationChannel.EMAIL, email,
				"Order confirmed", "Your order " + orderId + " has been confirmed.")));
	}

	@Transactional
	public NotificationResponse enqueue(UUID customerId, String email, CreateNotificationRequest request) {
		if (request.channel() != NotificationChannel.EMAIL && request.channel() != NotificationChannel.IN_APP)
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "SMS and push delivery are not configured");
		String recipient = request.channel() == NotificationChannel.EMAIL ? email : customerId.toString();
		return NotificationResponse.from(repository.save(new Notification(customerId, request.eventType(),
				request.channel(), recipient, request.subject(), request.message())));
	}
	@Transactional(readOnly = true)
	public List<NotificationResponse> getAll(UUID customerId) {
		return repository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
				.map(NotificationResponse::from).toList();
	}
	@Transactional(readOnly = true)
	public NotificationResponse get(UUID customerId, UUID id) {
		return repository.findByIdAndCustomerId(id, customerId).map(NotificationResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
	}
}
