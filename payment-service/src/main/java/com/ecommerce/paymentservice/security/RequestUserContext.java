package com.ecommerce.paymentservice.security;

import java.util.UUID;

public final class RequestUserContext {
	private static final ThreadLocal<Identity> CURRENT = new ThreadLocal<>();

	private RequestUserContext() {}

	public static void set(Identity identity) { CURRENT.set(identity); }

	public static Identity current() {
		Identity identity = CURRENT.get();
		if (identity == null) {
			throw new IllegalStateException("No authenticated user is associated with this request");
		}
		return identity;
	}

	public static void clear() { CURRENT.remove(); }

	public record Identity(UUID userId, String email) {}
}
