package com.ecommerce.order.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.RequestInterceptor;

@Configuration
public class FeignUserIdentityConfiguration {

	@Bean
	RequestInterceptor requestUserIdentityInterceptor() {
		return template -> {
			RequestUserIdentity identity = RequestUserContext.current();
			if (identity != null) {
				template.removeHeader("X-User-Id");
				template.removeHeader("Authorization");
				template.header("X-User-Id", identity.userId().toString());
				template.header("Authorization", "Bearer " + identity.tokenValue());
			}
		};
	}
}
