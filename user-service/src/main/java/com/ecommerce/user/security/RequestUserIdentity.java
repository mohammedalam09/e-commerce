package com.ecommerce.user.security;

import java.util.UUID;

public record RequestUserIdentity(UUID userId, String email, String tokenValue, String tokenId) {
}
