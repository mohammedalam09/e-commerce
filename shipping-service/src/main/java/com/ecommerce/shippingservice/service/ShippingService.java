package com.ecommerce.shippingservice.service;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.ecommerce.shippingservice.api.CreateShipmentRequest;
import com.ecommerce.shippingservice.api.ShipmentResponse;
import com.ecommerce.shippingservice.api.UpdateShipmentStatusRequest;
import com.ecommerce.shippingservice.entity.Shipment;
import com.ecommerce.shippingservice.repository.ShipmentRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShippingService {
	private final ShipmentRepository repository;

	@Transactional
	public ShipmentResponse create(UUID customerId, CreateShipmentRequest request) {
		if (repository.existsByOrderId(request.orderId()))
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment already exists for order");
		return ShipmentResponse.from(repository.save(new Shipment(request.orderId(), customerId,
				request.recipientName(), request.phoneNumber(), request.addressLine1(), request.city(),
				request.state(), request.country(), request.postalCode())));
	}

	@Transactional
	public ShipmentResponse createForOrder(UUID customerId, CreateShipmentRequest request) {
		Shipment existing = repository.findByOrderId(request.orderId()).orElse(null);
		if (existing != null) {
			if (!existing.getCustomerId().equals(customerId)
					|| !existing.getRecipientName().equals(request.recipientName().trim())
					|| !existing.getPhoneNumber().equals(request.phoneNumber().trim())
					|| !existing.getAddressLine1().equals(request.addressLine1().trim())
					|| !existing.getCity().equals(request.city().trim())
					|| !existing.getState().equals(request.state().trim())
					|| !existing.getCountry().equals(request.country().trim())
					|| !existing.getPostalCode().equals(request.postalCode().trim()))
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment details do not match this order");
			return ShipmentResponse.from(existing);
		}
		return ShipmentResponse.from(repository.save(new Shipment(request.orderId(), customerId,
				request.recipientName(), request.phoneNumber(), request.addressLine1(), request.city(),
				request.state(), request.country(), request.postalCode())));
	}

	@Transactional
	public void cancelForOrder(UUID orderId) {
		Shipment shipment = repository.findByOrderId(orderId).orElse(null);
		if (shipment == null || shipment.getStatus() == com.ecommerce.shippingservice.entity.ShipmentStatus.CANCELLED) return;
		try {
			shipment.cancel();
		} catch (IllegalStateException failure) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, failure.getMessage(), failure);
		}
	}
	@Transactional(readOnly = true)
	public List<ShipmentResponse> getAll(UUID customerId) {
		return repository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
				.map(ShipmentResponse::from).toList();
	}
	@Transactional(readOnly = true)
	public ShipmentResponse get(UUID customerId, UUID shipmentId) {
		return repository.findByIdAndCustomerId(shipmentId, customerId).map(ShipmentResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found"));
	}
	@Transactional
	public ShipmentResponse updateStatus(UUID shipmentId, UpdateShipmentStatusRequest request) {
		Shipment shipment = repository.findById(shipmentId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found"));
		try {
			shipment.updateStatus(request.status());
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
		}
		return ShipmentResponse.from(shipment);
	}
}
