package com.ecommerce.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.exception.UserNotFoundException;
import com.ecommerce.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public UserResponse getByEmail(String email) {
		return userRepository.findByEmail(email)
				.map(UserResponse::from)
				.orElseThrow(UserNotFoundException::new);
	}

	@Transactional
	public void deleteByEmail(String email) {
		var user = userRepository.findByEmail(email)
				.orElseThrow(UserNotFoundException::new);
		userRepository.delete(user);
	}
}
