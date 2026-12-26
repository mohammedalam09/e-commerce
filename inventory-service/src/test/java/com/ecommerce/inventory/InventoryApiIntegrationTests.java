package com.ecommerce.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.inventory.repository.InventoryAdjustmentRepository;
import com.ecommerce.inventory.repository.InventoryProductRepository;
import com.ecommerce.inventory.repository.InventoryReservationRepository;
import com.ecommerce.inventory.service.TokenRevocationStore;

@SpringBootTest
@AutoConfigureMockMvc
@Import(InventoryApiIntegrationTests.SecurityTestConfiguration.class)
class InventoryApiIntegrationTests {

	private static final String ADMIN_TOKEN = "admin-token";
	private static final String USER_TOKEN = "user-token";
	private static final String ADMIN_ID = "c460d709-ebf9-41b8-ae96-54f86e76e70c";
	private static final String USER_ID = "b9e92253-0d61-4169-b282-f3eb1a1b40e8";
	private static final String SERVICE_TOKEN = "test-inventory-service-token-000000000000";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private InventoryAdjustmentRepository adjustmentRepository;

	@Autowired
	private InventoryReservationRepository reservationRepository;

	@Autowired
	private InventoryProductRepository productRepository;

	@BeforeEach
	void clearInventory() {
		adjustmentRepository.deleteAll();
		reservationRepository.deleteAll();
		productRepository.deleteAll();
	}

	@Test
	void adminCanManageStockAndOrderServiceCanReserveAndReleaseIt() throws Exception {
		mockMvc.perform(post("/api/inventory/products")
						.header("Authorization", "Bearer " + USER_TOKEN)
						.header("X-User-Id", USER_ID)
						.contentType(MediaType.APPLICATION_JSON)
						.content(validProductRequest()))
				.andExpect(status().isForbidden());

		String productId = mockMvc.perform(post("/api/inventory/products")
						.header("Authorization", "Bearer " + ADMIN_TOKEN)
						.header("X-User-Id", ADMIN_ID)
						.contentType(MediaType.APPLICATION_JSON)
						.content(validProductRequest()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.availableQuantity").value(3))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String id = com.jayway.jsonpath.JsonPath.read(productId, "$.id");

		mockMvc.perform(patch("/api/inventory/products/{productId}/stock", id)
						.header("Authorization", "Bearer " + ADMIN_TOKEN)
						.header("X-User-Id", ADMIN_ID)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"quantityDelta":2,"reason":"Restocked"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.availableQuantity").value(5));

		String orderId = java.util.UUID.randomUUID().toString();
		String reservationRequest = """
				{"orderId":"%s","items":[{"productId":"%s","quantity":2}]}
				""".formatted(orderId, id);

		mockMvc.perform(post("/internal/inventory/reservations")
						.header("X-Service-Token", SERVICE_TOKEN)
						.contentType(MediaType.APPLICATION_JSON)
						.content(reservationRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESERVED"))
				.andExpect(jsonPath("$.items[0].sku").value("SKU-1"))
				.andExpect(jsonPath("$.items[0].unitPrice").value(19.99))
				.andExpect(jsonPath("$.items[0].currency").value("USD"));

		mockMvc.perform(post("/internal/inventory/reservations")
						.header("X-Service-Token", SERVICE_TOKEN)
						.contentType(MediaType.APPLICATION_JSON)
						.content(reservationRequest))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESERVED"));

		mockMvc.perform(post("/internal/inventory/reservations/{orderId}/release", orderId)
						.header("X-Service-Token", SERVICE_TOKEN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RELEASED"));

		mockMvc.perform(post("/internal/inventory/reservations/{orderId}/release", orderId)
						.header("X-Service-Token", SERVICE_TOKEN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RELEASED"));

		String fulfilledOrderId = java.util.UUID.randomUUID().toString();
		mockMvc.perform(post("/internal/inventory/reservations")
						.header("X-Service-Token", SERVICE_TOKEN)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"orderId":"%s","items":[{"productId":"%s","quantity":2}]}
								""".formatted(fulfilledOrderId, id)))
				.andExpect(status().isOk());
		mockMvc.perform(post("/internal/inventory/reservations/{orderId}/fulfill", fulfilledOrderId)
						.header("X-Service-Token", SERVICE_TOKEN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FULFILLED"));
		mockMvc.perform(post("/internal/inventory/reservations/{orderId}/compensate", fulfilledOrderId)
						.header("X-Service-Token", SERVICE_TOKEN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESTOCKED"));
		mockMvc.perform(post("/internal/inventory/reservations/{orderId}/compensate", fulfilledOrderId)
						.header("X-Service-Token", SERVICE_TOKEN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESTOCKED"));
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
						"/api/inventory/products/{productId}", id)
						.header("Authorization", "Bearer " + ADMIN_TOKEN)
						.header("X-User-Id", ADMIN_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.availableQuantity").value(5));
	}

	@Test
	void internalReservationRequiresServiceToken() throws Exception {
		mockMvc.perform(post("/internal/inventory/reservations")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"orderId":"c460d709-ebf9-41b8-ae96-54f86e76e70c","items":[{"productId":"b9e92253-0d61-4169-b282-f3eb1a1b40e8","quantity":1}]}
								"""))
				.andExpect(status().isUnauthorized());
	}

	private String validProductRequest() {
		return """
				{"sku":"SKU-1","name":"Product one","brand":"Acme","color":"Blue","size":"M","price":19.99,"currency":"USD","initialQuantity":3}
				""";
	}

	@TestConfiguration
	static class SecurityTestConfiguration {

		@Bean
		@Primary
		JwtDecoder testJwtDecoder() {
			return token -> {
				Instant now = Instant.now();
				boolean admin = ADMIN_TOKEN.equals(token);
				return Jwt.withTokenValue(token)
						.header("alg", "HS256")
						.subject(admin ? ADMIN_ID : USER_ID)
						.issuedAt(now)
						.expiresAt(now.plusSeconds(600))
//						.id(token)
						.claim("iss", "user-service")
						.claim("email", admin ? "admin@example.com" : "user@example.com")
						.claim("role", admin ? "ADMIN" : "USER")
						.build();
			};
		}

		@Bean
		@Primary
		TokenRevocationStore tokenRevocationStore() {
			return tokenId -> false;
		}
	}
}
