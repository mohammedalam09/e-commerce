package com.ecommerce.notificationservice.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class ServiceTokenFilter extends OncePerRequestFilter {
	private final byte[] expected;

	public ServiceTokenFilter(String token) {
		expected = token.getBytes(StandardCharsets.UTF_8);
		if (expected.length < 32) throw new IllegalArgumentException("INVENTORY_SERVICE_TOKEN must be at least 32 characters");
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith("/internal/");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String token = request.getHeader("X-Service-Token");
		if (token == null || !MessageDigest.isEqual(expected, token.getBytes(StandardCharsets.UTF_8))) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid service credentials");
			return;
		}
		chain.doFilter(request, response);
	}
}
