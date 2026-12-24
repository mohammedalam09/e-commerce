package com.ecommerce.cart.client;

import java.util.UUID;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.ecommerce.cart.dto.ProductDetailsResponse;
import com.ecommerce.cart.exception.InvalidCartItemException;
import com.ecommerce.cart.exception.ProductServiceUnavailableException;

@Component
public class ProductClient {

	private final RestClient restClient;

	public ProductClient(@LoadBalanced RestClient.Builder loadBalancedRestClientBuilder) {
		this.restClient = loadBalancedRestClientBuilder
				.baseUrl("http://PRODUCT-SERVICE")
				.build();
	}

	public ProductDetailsResponse getById(UUID productId) {
		try {
			ProductDetailsResponse product = restClient.get()
					.uri("/api/products/{productId}", productId)
					.retrieve()
					.body(ProductDetailsResponse.class);
			if (product == null) {
				throw new ProductServiceUnavailableException();
			}
			return product;
		} catch (HttpClientErrorException.NotFound exception) {
			throw new InvalidCartItemException("Product is not available: " + productId);
		} catch (RestClientResponseException | ResourceAccessException exception) {
			throw new ProductServiceUnavailableException(exception);
		}
	}
}
