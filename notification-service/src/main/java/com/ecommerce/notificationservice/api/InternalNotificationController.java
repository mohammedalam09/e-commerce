package com.ecommerce.notificationservice.api;

import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
@Hidden
public class InternalNotificationController {
	private final NotificationService service;

	public record OrderNotificationRequest(@NotNull UUID orderId, @NotNull UUID customerId,
			@Email @Size(max = 254) String email) {}

	@PostMapping("/orders/confirmed")
	public NotificationResponse confirmed(@Valid @RequestBody OrderNotificationRequest request) {
		return service.enqueueOrder(request.customerId(), request.email(), request.orderId());
	}
}
