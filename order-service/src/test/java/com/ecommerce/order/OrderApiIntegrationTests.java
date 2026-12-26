package com.ecommerce.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ecommerce.order.config.SecurityConfig;
import com.ecommerce.order.controller.OrderController;
import com.ecommerce.order.dto.OrderItemResponse;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.GlobalExceptionHandler;
import com.ecommerce.order.exception.OrderCannotBeCancelledException;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.service.OrderService;
import com.ecommerce.order.service.TokenRevocationStore;

@WebMvcTest(
		controllers = OrderController.class,
		properties = "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import({
	SecurityConfig.class,
	GlobalExceptionHandler.class,
	OrderApiIntegrationTests.SecurityTestConfiguration.class
})
class OrderApiIntegrationTests {

	private static final String TOKEN = "buyer-token";
	private static final String OTHER_TOKEN = "other-buyer-token";
	private static final String BUYER_ID = "b9e92253-0d61-4169-b282-f3eb1a1b40e8";
	private static final String OTHER_BUYER_ID = "c460d709-ebf9-41b8-ae96-54f86e76e70c";
	private static final UUID ORDER_ID = UUID.fromString("96f30d45-9f62-4f4d-b839-332bcf137a43");
	private static final UUID IDEMPOTENCY_KEY = UUID.fromString("f1b76fd2-a97c-4552-b1c0-7a74c75a7996");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderService orderService;

	@MockitoBean
	private TokenRevocationStore tokenRevocationStore;

	@Test
	void placingAnOrderRequiresAuthentication() throws Exception {
		mockMvc.perform(post("/api/orders")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validOrderRequest()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void authenticatedCustomerCanReadAndCancelOnlyTheirOrders() throws Exception {
		OrderResponse pending = response(OrderStatus.PENDING);
		when(orderService.place(
				eq(UUID.fromString(BUYER_ID)),
				eq("buyer@example.com"),
				eq(IDEMPOTENCY_KEY),
				isNull(),
				any(PlaceOrderRequest.class)))
				.thenReturn(pending);
		when(orderService.getAll(UUID.fromString(BUYER_ID))).thenReturn(List.of(pending));
		when(orderService.getAll(UUID.fromString(OTHER_BUYER_ID))).thenReturn(List.of());
		when(orderService.cancel(UUID.fromString(OTHER_BUYER_ID), ORDER_ID))
				.thenThrow(new OrderNotFoundException());
		when(orderService.cancel(UUID.fromString(BUYER_ID), ORDER_ID))
				.thenReturn(response(OrderStatus.CANCELLED))
				.thenThrow(new OrderCannotBeCancelledException());

		mockMvc.perform(post("/api/orders")
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID)
						.header("Idempotency-Key", IDEMPOTENCY_KEY)
						.contentType(MediaType.APPLICATION_JSON)
						.content(validOrderRequest()))
				.andExpect(status().isAccepted())
				.andExpect(header().string("Location", "/api/orders/" + ORDER_ID))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].quantity").value(2));

		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", OTHER_BUYER_ID))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + TOKEN))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get("/api/orders")
						.header("Authorization", "Bearer " + OTHER_TOKEN)
						.header("X-User-Id", OTHER_BUYER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(patch("/api/orders/{orderId}/cancel", ORDER_ID)
						.header("Authorization", "Bearer " + OTHER_TOKEN)
						.header("X-User-Id", OTHER_BUYER_ID))
				.andExpect(status().isNotFound());
		mockMvc.perform(patch("/api/orders/{orderId}/cancel", ORDER_ID)
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"));
		mockMvc.perform(patch("/api/orders/{orderId}/cancel", ORDER_ID)
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID))
				.andExpect(status().isConflict());
	}

	@Test
	void invalidOrderIsRejected() throws Exception {
		mockMvc.perform(post("/api/orders")
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID)
						.header("Idempotency-Key", IDEMPOTENCY_KEY)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"items":[]}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void checkoutRequiresPaymentMethodAndShippingDestination() throws Exception {
		mockMvc.perform(post("/api/orders")
						.header("Authorization", "Bearer " + TOKEN)
						.header("X-User-Id", BUYER_ID)
						.header("Idempotency-Key", IDEMPOTENCY_KEY)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"items":[{"productId":"96f30d45-9f62-4f4d-b839-332bcf137a43","quantity":1]}
								"""))
				.andExpect(status().isBadRequest());
	}

	private OrderResponse response(OrderStatus status) {
		return new OrderResponse(
				ORDER_ID,
				status,
				List.of(new OrderItemResponse(
						UUID.randomUUID(), 2, "SKU-123", new BigDecimal("19.99"), "USD")),
				"UPI",
				new com.ecommerce.order.dto.ShippingDestination(
						"Buyer", "1234567890", "1 Main St", "Pune", "MH", "India", "411001"),
				Instant.parse("2025-01-01T00:00:00Z"));
	}

	private String validOrderRequest() {
		return """
				{"items":[{"productId":"%s","quantity":2}],"paymentMethod":"UPI",
				"shippingDestination":{"recipientName":"Buyer","phoneNumber":"1234567890",
				"addressLine1":"1 Main St","city":"Pune","state":"MH","country":"India","postalCode":"411001"}}
				""".formatted(UUID.randomUUID());
	}

	@TestConfiguration
	static class SecurityTestConfiguration {

		@Bean
		@Primary
		JwtDecoder testJwtDecoder() {
			return token -> {
				Instant now = Instant.now();
				String subject = OTHER_TOKEN.equals(token) ? OTHER_BUYER_ID : BUYER_ID;
				return Jwt.withTokenValue(token)
						.header("alg", "HS256")
						.subject(subject)
						.issuedAt(now)
						.expiresAt(now.plusSeconds(600))
//						.id(token)
						.claim("iss", "user-service")
						.claim("email", OTHER_TOKEN.equals(token)
								? "other-buyer@example.com"
								: "buyer@example.com")
						.build();
			};
		}
	}
}
