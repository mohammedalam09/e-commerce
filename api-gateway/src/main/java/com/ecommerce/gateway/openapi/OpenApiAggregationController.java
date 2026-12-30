package com.ecommerce.gateway.openapi;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.ecommerce.gateway.openapi.OpenApiAggregator.ServiceSpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.node.ObjectNode;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
public class OpenApiAggregationController {

	private static final int MAX_CONCURRENT_SPECS = 4;
	private static final Duration SPEC_TIMEOUT = Duration.ofSeconds(10);
	private static final List<Service> USER_SERVICES = List.of(
			new Service("user", "User Service"),
			new Service("product", "Product Service"),
			new Service("cart", "Cart Service"),
			new Service("order", "Order Service"),
			new Service("payment", "Payment Service"),
			new Service("shipping", "Shipping Service"),
			new Service("notification", "Notification Service"));
	private static final List<Service> ADMIN_SERVICES = List.of(
			new Service("inventory", "Inventory Service"));

	private final WebClient webClient;
	private final OpenApiAggregator aggregator;
	private final ReactiveJwtDecoder jwtDecoder;

	public OpenApiAggregationController(
			WebClient.Builder openApiWebClientBuilder,
			OpenApiAggregator aggregator,
			ReactiveJwtDecoder jwtDecoder) {
		this.webClient = openApiWebClientBuilder.build();
		this.aggregator = aggregator;
		this.jwtDecoder = jwtDecoder;
	}

	@GetMapping(path = "/api/openapi", produces = "application/json")
	public Mono<ObjectNode> aggregate(@RequestHeader HttpHeaders incomingHeaders) {
		String authorization = incomingHeaders.getFirst(HttpHeaders.AUTHORIZATION);
		String token = bearerToken(authorization);
		if (token == null) {
			return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required"));
		}

		long start = System.nanoTime();
		return jwtDecoder.decode(token)
				.flatMap(jwt -> {
					String subject = jwt.getSubject();
					Object emailClaim = jwt.getClaims().get("email");
					if (!StringUtils.hasText(subject)
							|| !(emailClaim instanceof String email)
							|| !StringUtils.hasText(email)) {
						return Mono.error(new ResponseStatusException(
								HttpStatus.UNAUTHORIZED, "Authentication token is invalid"));
					}
					try {
						UUID.fromString(subject);
					} catch (IllegalArgumentException exception) {
						return Mono.error(new ResponseStatusException(
								HttpStatus.UNAUTHORIZED, "Authentication token is invalid"));
					}
					String role = jwt.getClaimAsString("role");
					List<Service> services = servicesForRole(role);
					log.info("Aggregating OpenAPI specs: role={}, services={}", role, services.size());
					return Flux.fromIterable(services)
							.flatMapSequential(service -> fetchSpec(service, authorization, subject),
									MAX_CONCURRENT_SPECS)
							.collectList()
							.map(aggregator::aggregate);
				})
				.onErrorMap(JwtException.class,
						error -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication token is invalid"))
				.doOnSuccess(document -> log.info("Aggregated OpenAPI specs in {} ms", elapsedMillis(start)))
				.doOnError(error -> log.warn("OpenAPI aggregation failed after {} ms: {}",
						elapsedMillis(start), error.getMessage()));
	}

	private static long elapsedMillis(long startNanos) {
		return Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
	}

	private List<Service> servicesForRole(String role) {
		return switch (role == null ? "" : role) {
			case "USER" -> USER_SERVICES;
			case "ADMIN" -> ADMIN_SERVICES;
			default -> throw new ResponseStatusException(
					HttpStatus.FORBIDDEN, "No API catalog is available for this role");
		};
	}

	private String bearerToken(String authorization) {
		if (authorization == null || !authorization.startsWith("Bearer ")) {
			return null;
		}
		String token = authorization.substring(7);
		return StringUtils.hasText(token) && token.chars().noneMatch(Character::isWhitespace) ? token : null;
	}

	private Mono<ServiceSpec> fetchSpec(Service service, String authorization, String userId) {
		// elapsed() measures from subscription, so time spent queued behind other specs is excluded
		return webClient.get()
				.uri("http://" + service.id().toUpperCase() + "-SERVICE/v3/api-docs")
				.header(HttpHeaders.AUTHORIZATION, authorization)
				.header("X-User-Id", userId)
				.retrieve()
				.bodyToMono(ObjectNode.class)
				.timeout(SPEC_TIMEOUT)
				.elapsed()
				.map(timed -> {
					log.info("Fetched OpenAPI spec from {} in {} ms", service.id(), timed.getT1());
					return new ServiceSpec(service.id(), service.displayName(), timed.getT2());
				})
				.doOnError(error -> log.warn("Failed to fetch OpenAPI spec from {}: {}",
						service.id(), error.toString()))
				.onErrorMap(WebClientResponseException.class, error -> downstreamFailure(service, error))
				.onErrorMap(error -> !(error instanceof ResponseStatusException),
						error -> new ResponseStatusException(
								HttpStatus.BAD_GATEWAY,
								"Failed to retrieve OpenAPI specification from " + service.displayName(),
								error));
	}

	private ResponseStatusException downstreamFailure(Service service, WebClientResponseException error) {
		HttpStatus status = error.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()
				? HttpStatus.UNAUTHORIZED
				: error.getStatusCode().value() == HttpStatus.FORBIDDEN.value()
						? HttpStatus.FORBIDDEN
						: HttpStatus.BAD_GATEWAY;
		return new ResponseStatusException(
				status,
				service.displayName() + " OpenAPI endpoint returned HTTP " + error.getStatusCode().value());
	}

	private record Service(String id, String displayName) {
	}
}
