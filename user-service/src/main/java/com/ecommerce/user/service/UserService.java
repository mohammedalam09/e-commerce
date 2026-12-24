package com.ecommerce.user.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.exception.UserNotFoundException;
import com.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public UserResponse getById(UUID userId) {
		log.debug("Fetching user profile: userId={}", userId);
		return userRepository.findById(userId)
				.map(UserResponse::from)
				.orElseThrow(UserNotFoundException::new);
	}

	@Transactional
	public void deleteById(UUID userId) {
		var user = userRepository.findById(userId)
				.orElseThrow(UserNotFoundException::new);
		userRepository.delete(user);
		log.info("User account deleted: userId={}", userId);
	}
}
