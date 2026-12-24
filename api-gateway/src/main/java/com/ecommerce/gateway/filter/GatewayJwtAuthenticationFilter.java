package com.ecommerce.gateway.filter;

import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class GatewayJwtAuthenticationFilter implements GlobalFilter, Ordered {

	public static final String USER_ID_HEADER = "X-User-Id";

	private final ReactiveJwtDecoder jwtDecoder;

	public GatewayJwtAuthenticationFilter(ReactiveJwtDecoder jwtDecoder) {
		this.jwtDecoder = jwtDecoder;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		Route route = exchange.getAttribute(
				org.springframework.cloud.gateway.support.ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
		ServerWebExchange sanitizedExchange = exchange.mutate()
				.request(exchange.getRequest().mutate()
						.headers(headers -> headers.remove(USER_ID_HEADER))
						.build())
				.build();

		boolean authenticatedRoute = route == null
				|| !Boolean.FALSE.equals(route.getMetadata().get("authenticated"));
		if (!authenticatedRoute) {
			return chain.filter(sanitizedExchange);
		}

		String token = bearerToken(exchange.getRequest().getHeaders());
		if (token == null) {
			return unauthorized(exchange);
		}

		return jwtDecoder.decode(token)
				.flatMap(jwt -> authenticatedExchange(sanitizedExchange, chain, jwt))
				.onErrorResume(JwtException.class, error -> unauthorized(exchange));
	}

	private Mono<Void> authenticatedExchange(
			ServerWebExchange exchange,
			GatewayFilterChain chain,
			Jwt jwt) {
		String subject = jwt.getSubject();
		if (!StringUtils.hasText(subject) || !StringUtils.hasText(jwt.getClaimAsString("email"))) {
			return unauthorized(exchange);
		}
		try {
			UUID.fromString(subject);
		} catch (IllegalArgumentException exception) {
			return unauthorized(exchange);
		}

		return chain.filter(exchange.mutate()
				.request(exchange.getRequest().mutate()
						.headers(headers -> headers.set(USER_ID_HEADER, subject))
						.build())
				.build());
	}

	private String bearerToken(HttpHeaders headers) {
		String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
		if (authorization == null || !authorization.startsWith("Bearer ")) {
			return null;
		}
		String token = authorization.substring(7);
		if (!StringUtils.hasText(token) || token.chars().anyMatch(Character::isWhitespace)) {
			return null;
		}
		return token;
	}

	private Mono<Void> unauthorized(ServerWebExchange exchange) {
		exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
		return exchange.getResponse().setComplete();
	}

	@Override
	public int getOrder() {
		return -100;
	}
}
