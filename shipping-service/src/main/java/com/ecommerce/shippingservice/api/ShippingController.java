package com.ecommerce.shippingservice.api;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ecommerce.shippingservice.security.RequestUserContext;
import com.ecommerce.shippingservice.service.ShippingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/shipping/shipments")
@RequiredArgsConstructor
public class ShippingController {
	private final ShippingService service;
	@PostMapping @ResponseStatus(HttpStatus.CREATED)
	public ShipmentResponse create(@Valid @RequestBody CreateShipmentRequest request) {
		return service.create(RequestUserContext.current().userId(), request);
	}
	@GetMapping
	public List<ShipmentResponse> getAll() { return service.getAll(RequestUserContext.current().userId()); }
	@GetMapping("/{id}")
	public ShipmentResponse get(@PathVariable UUID id) { return service.get(RequestUserContext.current().userId(), id); }
	@PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')")
	public ShipmentResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateShipmentStatusRequest request) {
		return service.updateStatus(id, request);
	}
}
