package com.ecommerce.paymentservice.security;

import java.io.IOException;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RequestUserIdentityFilter extends OncePerRequestFilter {
	@Override
	protected void doFilterInternal(
			HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		RequestUserContext.clear();
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
			chain.doFilter(request, response);
			return;
		}
		try {
			if (jwt.getSubject() == null || jwt.getClaimAsString("email") == null
					|| !UUID.fromString(jwt.getSubject()).equals(
							UUID.fromString(request.getHeader("X-User-Id")))) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid gateway user identity");
				return;
			}
			RequestUserContext.set(new RequestUserContext.Identity(
					UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("email")));
		} catch (IllegalArgumentException | NullPointerException exception) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid gateway user identity");
			return;
		}
		try {
			chain.doFilter(request, response);
		} finally {
			RequestUserContext.clear();
		}
	}
}
