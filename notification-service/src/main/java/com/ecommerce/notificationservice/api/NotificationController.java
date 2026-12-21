package com.ecommerce.notificationservice.api;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.ecommerce.notificationservice.security.RequestUserContext;
import com.ecommerce.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
	private final NotificationService service;
	@PostMapping @ResponseStatus(HttpStatus.ACCEPTED)
	public NotificationResponse enqueue(@Valid @RequestBody CreateNotificationRequest request) {
		var user = RequestUserContext.current();
		return service.enqueue(user.userId(), user.email(), request);
	}
	@GetMapping
	public List<NotificationResponse> getAll() { return service.getAll(RequestUserContext.current().userId()); }
	@GetMapping("/{id}")
	public NotificationResponse get(@PathVariable UUID id) { return service.get(RequestUserContext.current().userId(), id); }
}
