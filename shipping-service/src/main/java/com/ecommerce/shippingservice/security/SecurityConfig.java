package com.ecommerce.shippingservice.security;

import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
	@Bean SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
		byte[] key = Base64.getDecoder().decode(secret);
		if (key.length < 32) throw new IllegalArgumentException("JWT_SECRET must decode to 32 bytes");
		return new SecretKeySpec(key, "HmacSHA256");
	}
	@Bean JwtDecoder jwtDecoder(SecretKey key, StringRedisTemplate redis) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
		OAuth2TokenValidator<Jwt> revoked = jwt -> {
			String id = jwt.getId();
			if (id == null || Boolean.TRUE.equals(redis.hasKey("auth:revoked:" + id)))
				return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token revoked or missing identifier", null));
			return OAuth2TokenValidatorResult.success();
		};
		decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("user-service"), revoked));
		return decoder;
	}
	@Bean SecurityFilterChain securityFilterChain(HttpSecurity http,
			@Value("${app.service-token}") String serviceToken) throws Exception {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			String role = jwt.getClaimAsString("role");
			return role == null
					? List.<GrantedAuthority>of()
					: List.of(new SimpleGrantedAuthority("ROLE_" + role));
		});
		return http.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(a -> a
						.requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info",
								"/actuator/prometheus").permitAll()
						.requestMatchers("/internal/**").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(r -> r.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
				.addFilterBefore(new ServiceTokenFilter(serviceToken), BearerTokenAuthenticationFilter.class)
				.addFilterAfter(new RequestUserIdentityFilter(), BearerTokenAuthenticationFilter.class).build();
	}
}
