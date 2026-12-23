package com.ecommerce.cart.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

import com.ecommerce.cart.dto.AddToCartRequest;
import com.ecommerce.cart.dto.CartResponse;
import com.ecommerce.cart.dto.CheckoutRequest;
import com.ecommerce.cart.dto.OrderResponse;
import com.ecommerce.cart.entity.Cart;
import com.ecommerce.cart.security.RequestUserContext;
import com.ecommerce.cart.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

	private final CartService cartService;

	@PostMapping("/items")
	@ResponseStatus(HttpStatus.CREATED)
	public CartResponse addToCart(@Valid @RequestBody AddToCartRequest request) {
		UUID userId = RequestUserContext.currentUserId();
		Cart updatedCart = cartService.addItemToCart(userId, request.productId(), request.quantity());
		return CartResponse.from(updatedCart);
	}

	@GetMapping
	public CartResponse getCart() {
		UUID userId = RequestUserContext.currentUserId();
		Cart cart = cartService.getCartByUserId(userId);
		return CartResponse.from(cart);
	}

	@DeleteMapping("/items/{productId}")
	public CartResponse removeItem(@PathVariable UUID productId) {
		UUID userId = RequestUserContext.currentUserId();
		Cart updatedCart = cartService.removeItemFromCart(userId, productId);
		return CartResponse.from(updatedCart);
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void clearCart() {
		UUID userId = RequestUserContext.currentUserId();
		cartService.clearCart(userId);
	}

	@PostMapping("/checkout")
	public ResponseEntity<OrderResponse> checkout(
			@RequestHeader(name = "Idempotency-Key") UUID idempotencyKey,
			@Valid @RequestBody CheckoutRequest request) {
		UUID userId = RequestUserContext.currentUserId();
		OrderResponse accepted = cartService.checkout(userId, idempotencyKey, request);
		return ResponseEntity.accepted().body(accepted);
	}
}
