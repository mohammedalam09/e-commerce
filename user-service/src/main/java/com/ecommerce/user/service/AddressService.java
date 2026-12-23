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
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AddressService {

	private final AddressRepository addressRepository;
	private final UserRepository userRepository;

	@Transactional
	public AddressResponse create(UUID userId, AddressRequest request) {
		User user = getUser(userId);
		if (request.defaultAddress()) {
			clearDefaultAddress(user.getId());
		}
		Address address = new Address(user);
		updateDetails(address, request);
		Address savedAddress = addressRepository.save(address);
		log.info("Address created: userId={}, addressId={}", userId, savedAddress.getId());
		return AddressResponse.from(savedAddress);
	}

	@Transactional(readOnly = true)
	public List<AddressResponse> getAll(UUID userId) {
		User user = getUser(userId);
		List<AddressResponse> addresses = addressRepository
				.findAllByUserIdOrderByDefaultAddressDescCreatedAtDesc(user.getId())
				.stream()
				.map(AddressResponse::from)
				.toList();
		log.debug("Fetched addresses: userId={}, count={}", userId, addresses.size());
		return addresses;
	}

	@Transactional
	public AddressResponse update(UUID userId, UUID addressId, AddressPatchRequest request) {
		User user = getUser(userId);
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
		Address savedAddress = addressRepository.save(address);
		log.info("Address updated: userId={}, addressId={}", userId, addressId);
		return AddressResponse.from(savedAddress);
	}

	@Transactional
	public void delete(UUID userId, UUID addressId) {
		User user = getUser(userId);
		addressRepository.delete(getAddress(addressId, user.getId()));
		log.info("Address deleted: userId={}, addressId={}", userId, addressId);
	}

	private User getUser(UUID userId) {
		return userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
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
