package com.ecommerce.user.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.ecommerce.user.entity.User;

@Service
public class JwtService {

	private final JwtEncoder jwtEncoder;
	private final long expirationSeconds;

	public JwtService(JwtEncoder jwtEncoder, @Value("${app.jwt.expiration:PT15M}") java.time.Duration expiration) {
		this.jwtEncoder = jwtEncoder;
		this.expirationSeconds = expiration.toSeconds();
	}

	public String createToken(User user) {
		Instant issuedAt = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("user-service")
				.issuedAt(issuedAt)
				.expiresAt(issuedAt.plus(expirationSeconds, ChronoUnit.SECONDS))
				.id(UUID.randomUUID().toString())
				.subject(user.getId().toString())
				.claim("email", user.getEmail())
				.claim("role", user.getRole().name())
				.build();
		return jwtEncoder.encode(JwtEncoderParameters.from(
				org.springframework.security.oauth2.jwt.JwsHeader.with(MacAlgorithm.HS256).build(),
				claims)).getTokenValue();
	}

	public long getExpirationSeconds() {
		return expirationSeconds;
	}
}
