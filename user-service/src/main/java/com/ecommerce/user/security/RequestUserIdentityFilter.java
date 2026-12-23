package com.ecommerce.user.security;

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
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		RequestUserContext.clear();
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
			filterChain.doFilter(request, response);
			return;
		}

		UUID tokenUserId;
		try {
			if (jwt.getSubject() == null || jwt.getClaimAsString("email") == null) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid gateway user identity");
				return;
			}
			tokenUserId = UUID.fromString(jwt.getSubject());
			String forwardedUserId = request.getHeader("X-User-Id");
			if (forwardedUserId == null || !tokenUserId.equals(UUID.fromString(forwardedUserId))) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid gateway user identity");
				return;
			}
		} catch (IllegalArgumentException exception) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid gateway user identity");
			return;
		}

		RequestUserContext.set(new RequestUserIdentity(
				tokenUserId,
				jwt.getClaimAsString("email"),
				jwt.getTokenValue(),
				jwt.getId()));
		try {
			filterChain.doFilter(request, response);
		} finally {
			RequestUserContext.clear();
		}
	}
}
