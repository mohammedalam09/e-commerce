package com.ecommerce.notificationservice.security;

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
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		RequestUserContext.clear();
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) { chain.doFilter(request, response); return; }
		try {
			UUID userId = UUID.fromString(jwt.getSubject());
			if (jwt.getClaimAsString("email") == null || !userId.equals(UUID.fromString(request.getHeader("X-User-Id")))) {
				response.sendError(401, "Invalid gateway user identity"); return;
			}
			RequestUserContext.set(new RequestUserContext.Identity(userId, jwt.getClaimAsString("email")));
		} catch (IllegalArgumentException | NullPointerException exception) {
			response.sendError(401, "Invalid gateway user identity"); return;
		}
		try { chain.doFilter(request, response); } finally { RequestUserContext.clear(); }
	}
}
