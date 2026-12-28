package com.ecommerce.cart.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ecommerce.cart.client.OrderClient;
import com.ecommerce.cart.client.ProductClient;
import com.ecommerce.cart.client.InventoryClient;
import com.ecommerce.cart.dto.CheckoutItemRequest;
import com.ecommerce.cart.dto.CheckoutRequest;
import com.ecommerce.cart.dto.OrderItemRequest;
import com.ecommerce.cart.dto.OrderRequest;
import com.ecommerce.cart.dto.OrderResponse;
import com.ecommerce.cart.dto.ProductDetailsResponse;
import com.ecommerce.cart.entity.Cart;
import com.ecommerce.cart.entity.CartItem;
import com.ecommerce.cart.exception.InsufficientCartStockException;
import com.ecommerce.cart.repository.CartRepositoryImpl;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartService {

	private final CartRepositoryImpl cartRepository;
	private final OrderClient orderClient;
	private final ProductClient productClient;
	private final InventoryClient inventoryClient;

	public Cart getCartByUserId(UUID userId) {
		return cartRepository.findByUserId(userId)
				.orElseGet(() -> {
					Cart newCart = Cart.create(userId);
					return cartRepository.save(newCart);
				});
	}

	public Cart addItemToCart(UUID userId, UUID productId, int quantity) {
		ProductDetailsResponse product = productClient.getById(productId);
		validateStock(productId, quantity);
		CartItem item = new CartItem(product.id(), quantity, product.sku(), product.price());
		Cart cart = getCartByUserId(userId);
		Cart updatedCart = cart.addItem(item);
		return cartRepository.save(updatedCart);
	}

	public Cart removeItemFromCart(UUID userId, UUID productId) {
		Cart cart = getCartByUserId(userId);
		Cart updatedCart = cart.removeItem(productId);
		return cartRepository.save(updatedCart);
	}

	public void clearCart(UUID userId) {
		Optional<Cart> cart = cartRepository.findByUserId(userId);
		cart.ifPresent(c -> {
			Cart clearedCart = c.clear();
			cartRepository.save(clearedCart);
		});
	}

	public OrderResponse checkout(
			UUID userId, UUID idempotencyKey, CheckoutRequest checkoutRequest) {
		Cart cart = getCartByUserId(userId);
		
		// Validate that cart items match checkout items
		validateCheckoutItems(cart, checkoutRequest);
		
		// Create order request from checkout request
		OrderRequest orderRequest = new OrderRequest(
				checkoutRequest.items().stream()
						.map(item -> new OrderItemRequest(item.productId(), item.quantity()))
						.toList());
		
		// Call order-service to place the order
		// Order placement is asynchronous. Cart contents remain until the order-service
		// publishes a CONFIRMED status event after inventory reservation and persistence.
		return orderClient.placeOrder(orderRequest, idempotencyKey, cart.updatedAt());
	}

	private void validateCheckoutItems(Cart cart, CheckoutRequest checkoutRequest) {
		if (cart.items().size() != checkoutRequest.items().size()) {
			throw new IllegalArgumentException("Cart items do not match checkout items");
		}
		
		for (CheckoutItemRequest checkoutItem : checkoutRequest.items()) {
			boolean found = cart.items().stream()
					.anyMatch(cartItem -> cartItem.productId().equals(checkoutItem.productId())
							&& cartItem.quantity() == checkoutItem.quantity());
			if (!found) {
				throw new IllegalArgumentException("Checkout item not found in cart: " + checkoutItem.productId());
			}
			validateStock(checkoutItem.productId(), checkoutItem.quantity());
		}
	}

	private void validateStock(UUID productId, int quantity) {
		long available = inventoryClient.getStock(productId).availableQuantity();
		if (available < quantity) {
			throw new InsufficientCartStockException(productId.toString(), quantity, available);
		}
	}
}
