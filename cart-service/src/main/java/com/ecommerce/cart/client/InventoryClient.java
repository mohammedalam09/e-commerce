package com.ecommerce.cart.client;

import java.util.UUID;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.ecommerce.cart.dto.StockResponse;
import com.ecommerce.cart.exception.InventoryServiceUnavailableException;

@Component
public class InventoryClient {

	private final RestClient restClient;

	public InventoryClient(@LoadBalanced RestClient.Builder loadBalancedRestClientBuilder) {
		this.restClient = loadBalancedRestClientBuilder
				.baseUrl("http://INVENTORY")
				.build();
	}

	public StockResponse getStock(UUID productId) {
		try {
			StockResponse stock = restClient.get()
					.uri("/api/inventory/{productId}", productId)
					.retrieve()
					.body(StockResponse.class);
			if (stock == null) {
				throw new InventoryServiceUnavailableException();
			}
			return stock;
		} catch (RestClientResponseException | ResourceAccessException exception) {
			throw new InventoryServiceUnavailableException(exception);
		}
	}
}
