package com.ecommerce.user.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;

import com.ecommerce.user.dto.UserResponse;
import com.ecommerce.user.service.TokenRevocationService;
import com.ecommerce.user.service.UserService;
import com.ecommerce.user.security.RequestUserContext;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/users")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class UserController {

	private final UserService userService;
	private final TokenRevocationService tokenRevocationService;

	@GetMapping
	public UserResponse getCurrentUser() {
		return userService.getById(RequestUserContext.currentUserId());
	}

	@DeleteMapping
	public ResponseEntity<Void> deleteCurrentUser(@AuthenticationPrincipal Jwt jwt) {
		tokenRevocationService.revoke(jwt);
		userService.deleteById(RequestUserContext.currentUserId());
		return ResponseEntity.noContent().build();
	}
}
