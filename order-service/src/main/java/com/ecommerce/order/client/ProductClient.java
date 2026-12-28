package com.ecommerce.order.client;

import java.util.UUID;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.ecommerce.order.dto.ProductDetails;
import com.ecommerce.order.exception.DependencyUnavailableException;

@Component
public class ProductClient {

	private final RestClient restClient;

	public ProductClient(@LoadBalanced RestClient.Builder builder) {
		restClient = builder.baseUrl("http://PRODUCT-SERVICE").build();
	}

	public ProductDetails getById(UUID productId) {
		try {
			ProductDetails product = restClient.get()
					.uri("/api/products/{productId}", productId)
					.retrieve()
					.body(ProductDetails.class);
			if (product == null || !productId.equals(product.id()) || product.price() == null
					|| product.sku() == null || product.currency() == null) {
				throw new IllegalStateException("Product service returned incomplete details for " + productId);
			}
			return product;
		} catch (RestClientResponseException exception) {
			if (exception.getStatusCode().value() == 404) {
				throw new IllegalArgumentException("Product is unavailable: " + productId, exception);
			}
			throw new DependencyUnavailableException("Product service", exception);
		} catch (ResourceAccessException exception) {
			throw new DependencyUnavailableException("Product service", exception);
		}
	}
}
