package com.ecommerce.user.config;

import java.util.Collections;
import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenApiCustomizer gatewayServer(@Value("${app.openapi.server-url}") String serverUrl) {
		return openApi -> {
			openApi.setServers(List.of(new Server().url(serverUrl)));
			if (openApi.getComponents() == null) {
				openApi.setComponents(new Components());
			}
			openApi.getComponents().addSecuritySchemes("bearerAuth", new SecurityScheme()
					.type(SecurityScheme.Type.HTTP)
					.scheme("bearer")
					.bearerFormat("JWT"));
			openApi.addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
			for (String publicPath : List.of("/api/auth/signup", "/api/auth/login")) {
				var pathItem = openApi.getPaths().get(publicPath);
				if (pathItem != null) {
					for (Operation operation : pathItem.readOperations()) {
						operation.setSecurity(Collections.emptyList());
					}
				}
			}
		};
	}
}
