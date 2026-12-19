package com.ecommerce.user.dto;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.user.entity.User;
import com.ecommerce.user.entity.UserRole;

public record UserResponse(
		UUID id,
		String email,
		String firstName,
		String lastName,
		UserRole role,
		Instant createdAt) {

	public static UserResponse from(User user) {
		return new UserResponse(
				user.getId(),
				user.getEmail(),
				user.getFirstName(),
				user.getLastName(),
				user.getRole(),
				user.getCreatedAt());
	}
}
