package com.ecommerce.order.config;

import java.io.IOException;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import com.ecommerce.order.security.RequestUserContext;
import com.ecommerce.order.security.RequestUserIdentity;

@Configuration
public class RestClientConfiguration {

	@Bean
	@LoadBalanced
	RestClient.Builder loadBalancedRestClientBuilder() {
		return RestClient.builder().requestInterceptor(new ClientHttpRequestInterceptor() {
			@Override
			public ClientHttpResponse intercept(
					HttpRequest request,
					byte[] body,
					ClientHttpRequestExecution execution) throws IOException {
				RequestUserIdentity identity = RequestUserContext.current();
				if (identity != null) {
					request.getHeaders().set("X-User-Id", identity.userId().toString());
					request.getHeaders().setBearerAuth(identity.tokenValue());
				}
				return execution.execute(request, body);
			}
		});
	}
}
