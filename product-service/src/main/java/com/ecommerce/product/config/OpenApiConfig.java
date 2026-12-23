package com.ecommerce.product.config;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenApiCustomizer gatewayServer(@Value("${app.openapi.server-url}") String serverUrl) {
		return openApi -> openApi.setServers(List.of(new Server().url(serverUrl)));
	}
}
