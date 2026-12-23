package com.ecommerce.user.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.user.dto.AddressPatchRequest;
import com.ecommerce.user.dto.AddressRequest;
import com.ecommerce.user.dto.AddressResponse;
import com.ecommerce.user.service.AddressService;
import com.ecommerce.user.security.RequestUserContext;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/user/address")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AddressController {

	private final AddressService addressService;

	@PostMapping
	public ResponseEntity<AddressResponse> create(
			@Valid @RequestBody AddressRequest request) {
		AddressResponse address = addressService.create(RequestUserContext.currentUserId(), request);
		return ResponseEntity.created(URI.create("/api/user/address/" + address.id())).body(address);
	}

	@GetMapping
	public List<AddressResponse> getAll() {
		return addressService.getAll(RequestUserContext.currentUserId());
	}

	@PatchMapping("/{addressId}")
	public AddressResponse update(
			@PathVariable UUID addressId,
			@Valid @RequestBody AddressPatchRequest request) {
		return addressService.update(RequestUserContext.currentUserId(), addressId, request);
	}

	@DeleteMapping("/{addressId}")
	public ResponseEntity<Void> delete(
			@PathVariable UUID addressId) {
		addressService.delete(RequestUserContext.currentUserId(), addressId);
		return ResponseEntity.noContent().build();
	}
}
