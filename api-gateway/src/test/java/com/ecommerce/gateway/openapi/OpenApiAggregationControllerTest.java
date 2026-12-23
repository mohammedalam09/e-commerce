package com.ecommerce.gateway.openapi;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.json.JsonMapper;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenApiAggregationControllerTest {

	private static final String TOKEN = "test-catalog-token";
	private static final String DOCUMENT =
			"{\"openapi\":\"3.0.1\",\"info\":{\"title\":\"Test API\",\"version\":\"1\"},\"paths\":{}}";

	@Test
	void userCatalogExcludesInventory() {
		Set<String> requestedServices = ConcurrentHashMap.newKeySet();

		var document = controller("USER", requestedServices).aggregate(headers()).block();

		assertThat(document).isNotNull();
		assertThat(requestedServices).containsExactlyInAnyOrder(
				"USER-SERVICE", "PRODUCT-SERVICE", "CART-SERVICE", "ORDER-SERVICE",
				"PAYMENT-SERVICE", "SHIPPING-SERVICE", "NOTIFICATION-SERVICE");
	}

	@Test
	void adminCatalogContainsOnlyInventory() {
		Set<String> requestedServices = ConcurrentHashMap.newKeySet();

		var document = controller("ADMIN", requestedServices).aggregate(headers()).block();

		assertThat(document).isNotNull();
		assertThat(requestedServices).containsExactly("INVENTORY-SERVICE");
	}

	@Test
	void skipsUnavailableServiceAndAggregatesAvailableSpecs() {
		Set<String> requestedServices = ConcurrentHashMap.newKeySet();

		var document = controller("USER", requestedServices, Set.of("CART-SERVICE"))
				.aggregate(headers())
				.block();

		assertThat(document).isNotNull();
		assertThat(document.path("x-service-info").has("user")).isTrue();
		assertThat(document.path("x-service-info").has("cart")).isFalse();
		assertThat(requestedServices).contains("CART-SERVICE", "USER-SERVICE");
	}

	@Test
	void unknownRoleIsForbiddenWithoutFetchingAnySpecs() {
		Set<String> requestedServices = ConcurrentHashMap.newKeySet();

		assertThatThrownBy(() -> controller("GUEST", requestedServices).aggregate(headers()).block())
				.isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("403 FORBIDDEN");
		assertThat(requestedServices).isEmpty();
	}

	private OpenApiAggregationController controller(String role, Set<String> requestedServices) {
		return controller(role, requestedServices, Set.of());
	}

	private OpenApiAggregationController controller(
			String role, Set<String> requestedServices, Set<String> unavailableServices) {
		Jwt jwt = Jwt.withTokenValue(TOKEN)
				.header("alg", "HS256")
				.subject(UUID.randomUUID().toString())
				.claim("email", "catalog@example.test")
				.claim("role", role)
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60))
				.build();
		ReactiveJwtDecoder decoder = ignored -> Mono.just(jwt);
		WebClient.Builder client = WebClient.builder().exchangeFunction(request -> {
			String serviceId = request.url().getHost().toUpperCase(Locale.ROOT);
			requestedServices.add(serviceId);
			if (unavailableServices.contains(serviceId)) {
				return Mono.just(ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE).build());
			}
			return Mono.just(ClientResponse.create(HttpStatus.OK)
					.header(HttpHeaders.CONTENT_TYPE, "application/json")
					.body(DOCUMENT)
					.build());
		});
		return new OpenApiAggregationController(
				client, new OpenApiAggregator(JsonMapper.builder().build()), decoder);
	}

	private HttpHeaders headers() {
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(TOKEN);
		return headers;
	}
}
