package com.ecommerce.order.client;

import java.util.List;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.ecommerce.order.dto.CustomerAddress;
import com.ecommerce.order.exception.DependencyUnavailableException;
import com.ecommerce.order.exception.MissingDeliveryAddressException;

@Component
public class CustomerClient {

	private final RestClient restClient;

	public CustomerClient(@LoadBalanced RestClient.Builder builder) {
		restClient = builder.baseUrl("http://USER-SERVICE").build();
	}

	public CustomerAddress getDefaultAddress() {
		try {
			List<CustomerAddress> addresses = restClient.get()
					.uri("/api/user/address")
					.retrieve()
					.body(new ParameterizedTypeReference<>() {
					});
			if (addresses == null) {
				throw new IllegalStateException("Customer service returned no address response");
			}
			return addresses.stream()
					.filter(CustomerAddress::defaultAddress)
					.findFirst()
					.orElseThrow(MissingDeliveryAddressException::new);
		} catch (RestClientResponseException | ResourceAccessException exception) {
			throw new DependencyUnavailableException("Customer service", exception);
		}
	}
}
