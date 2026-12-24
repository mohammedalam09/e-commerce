package com.ecommerce.cart.client;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.ecommerce.cart.dto.OrderRequest;
import com.ecommerce.cart.dto.OrderResponse;

import java.util.UUID;
import java.time.Instant;

@Component
public class OrderClient {

	private final RestClient restClient;

	public OrderClient(@LoadBalanced RestClient.Builder loadBalancedRestClientBuilder) {
		this.restClient = loadBalancedRestClientBuilder
				.baseUrl("http://ORDER-SERVICE")
				.build();
	}

	public OrderResponse placeOrder(
			OrderRequest request, UUID idempotencyKey, Instant cartUpdatedAt) {
		var requestSpec = restClient.post()
				.uri("/api/orders")
				.body(request)
				.header("X-Cart-Updated-At", cartUpdatedAt.toString());
		if (idempotencyKey != null) {
			requestSpec = requestSpec.header("Idempotency-Key", idempotencyKey.toString());
		}
		return requestSpec.retrieve()
				.body(OrderResponse.class);
	}
}
