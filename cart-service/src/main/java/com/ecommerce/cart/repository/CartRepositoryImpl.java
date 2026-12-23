package com.ecommerce.cart.repository;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import com.ecommerce.cart.entity.Cart;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class CartRepositoryImpl {

	private static final String CART_KEY_PREFIX = "cart:";
	private static final String ORDER_EVENT_KEY_PREFIX = "cart:confirmed-order:";
	private static final long CART_TTL_HOURS = 24;
	private static final DefaultRedisScript<Long> CLEAR_CART_ONCE = new DefaultRedisScript<>(
			"if redis.call('SET', KEYS[1], '1', 'NX', 'EX', 604800) "
					+ "then local value = redis.call('GET', KEYS[2]); "
					+ "if value then local ok, cart = pcall(cjson.decode, value); "
					+ "if ok and cart['updatedAt'] == ARGV[1] then "
					+ "return redis.call('DEL', KEYS[2]) end end; return 0 "
					+ "else return 0 end",
			Long.class);

	private final RedisTemplate<String, String> redisTemplate;
	private final ObjectMapper objectMapper;

	public Optional<Cart> findByUserId(UUID userId) {
		String cartJson = redisTemplate.opsForValue().get(getCartKey(userId));
		if (cartJson == null) {
			return Optional.empty();
		}
		try {
			return Optional.of(objectMapper.readValue(cartJson, Cart.class));
		} catch (Exception e) {
			return Optional.empty();
		}
	}

	public Cart save(Cart cart) {
		String cartJson;
		try {
			cartJson = objectMapper.writeValueAsString(cart);
		} catch (Exception e) {
			throw new RuntimeException("Failed to serialize cart", e);
		}
		redisTemplate.opsForValue().set(
				getCartKey(cart.userId()),
				cartJson,
				CART_TTL_HOURS,
				TimeUnit.HOURS);
		return cart;
	}

	public void deleteByUserId(UUID userId) {
		redisTemplate.delete(getCartKey(userId));
	}

	public void deleteByUserIdOnce(UUID userId, UUID orderId, java.time.Instant cartUpdatedAt) {
		redisTemplate.execute(
				CLEAR_CART_ONCE,
				java.util.List.of(ORDER_EVENT_KEY_PREFIX + orderId, getCartKey(userId)),
				cartUpdatedAt.toString());
	}

	private String getCartKey(UUID userId) {
		return CART_KEY_PREFIX + userId;
	}
}
