package com.ecommerce.inventory.security;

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

public class InventoryIdentityFilter extends OncePerRequestFilter {

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith("/api/inventory/");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid administrator identity");
			return;
		}
		try {
			String subject = jwt.getSubject();
			String forwardedUserId = request.getHeader("X-User-Id");
			if (subject == null || forwardedUserId == null
					|| !UUID.fromString(subject).equals(UUID.fromString(forwardedUserId))) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid administrator identity");
				return;
			}
		} catch (IllegalArgumentException exception) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid administrator identity");
			return;
		}
		filterChain.doFilter(request, response);
	}
}
