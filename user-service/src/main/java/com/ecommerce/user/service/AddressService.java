package com.ecommerce.user.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.user.dto.AddressPatchRequest;
import com.ecommerce.user.dto.AddressRequest;
import com.ecommerce.user.dto.AddressResponse;
import com.ecommerce.user.entity.Address;
import com.ecommerce.user.entity.User;
import com.ecommerce.user.exception.AddressNotFoundException;
import com.ecommerce.user.exception.UserNotFoundException;
import com.ecommerce.user.repository.AddressRepository;
import com.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AddressService {

	private final AddressRepository addressRepository;
	private final UserRepository userRepository;

	@Transactional
	public AddressResponse create(String email, AddressRequest request) {
		User user = getUser(email);
		if (request.defaultAddress()) {
			clearDefaultAddress(user.getId());
		}
		Address address = new Address(user);
		updateDetails(address, request);
		return AddressResponse.from(addressRepository.save(address));
	}

	@Transactional(readOnly = true)
	public List<AddressResponse> getAll(String email) {
		User user = getUser(email);
		return addressRepository.findAllByUserIdOrderByDefaultAddressDescCreatedAtDesc(user.getId())
				.stream()
				.map(AddressResponse::from)
				.toList();
	}

	@Transactional
	public AddressResponse update(String email, UUID addressId, AddressPatchRequest request) {
		User user = getUser(email);
		Address address = getAddress(addressId, user.getId());
		if (Boolean.TRUE.equals(request.defaultAddress())) {
			address.setDefaultAddress(false);
			clearDefaultAddress(user.getId());
		}
		address.patchDetails(
				request.label(),
				request.recipientName(),
				request.phoneNumber(),
				request.addressLine1(),
				request.addressLine2(),
				request.city(),
				request.stateProvince(),
				request.postalCode(),
				request.country(),
				request.defaultAddress());
		return AddressResponse.from(addressRepository.save(address));
	}

	@Transactional
	public void delete(String email, UUID addressId) {
		User user = getUser(email);
		addressRepository.delete(getAddress(addressId, user.getId()));
	}

	private User getUser(String email) {
		return userRepository.findByEmail(email).orElseThrow(UserNotFoundException::new);
	}

	private Address getAddress(UUID addressId, UUID userId) {
		return addressRepository.findByIdAndUserId(addressId, userId)
				.orElseThrow(AddressNotFoundException::new);
	}

	private void clearDefaultAddress(UUID userId) {
		addressRepository.clearDefaultAddress(userId);
	}

	private void updateDetails(Address address, AddressRequest request) {
		address.updateDetails(
				request.label(),
				request.recipientName(),
				request.phoneNumber(),
				request.addressLine1(),
				request.addressLine2(),
				request.city(),
				request.stateProvince(),
				request.postalCode(),
				request.country(),
				request.defaultAddress());
	}
}
