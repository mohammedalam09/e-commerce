package com.ecommerce.order.security;

import java.util.UUID;

public record RequestUserIdentity(UUID userId, String email, String tokenValue) {
}
