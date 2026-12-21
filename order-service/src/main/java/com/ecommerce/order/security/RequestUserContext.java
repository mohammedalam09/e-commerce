package com.ecommerce.order.security;

import java.util.UUID;

public final class RequestUserContext {

	private static final ThreadLocal<RequestUserIdentity> CURRENT = new ThreadLocal<>();

	private RequestUserContext() {
	}

	public static void set(RequestUserIdentity identity) {
		CURRENT.set(identity);
	}

	public static RequestUserIdentity current() {
		return CURRENT.get();
	}

	public static UUID currentUserId() {
		RequestUserIdentity identity = CURRENT.get();
		if (identity == null) {
			throw new IllegalStateException("No authenticated user is associated with this request");
		}
		return identity.userId();
	}

	public static void clear() {
		CURRENT.remove();
	}
}
