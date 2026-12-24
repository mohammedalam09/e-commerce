package com.ecommerce.cart.service;

import java.io.IOException;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.cart.dto.OrderStatusEvent;
import com.ecommerce.cart.repository.CartRepositoryImpl;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderStatusEventListener {

	private final ObjectMapper objectMapper;
	private final CartRepositoryImpl cartRepository;

	@KafkaListener(topics = "${app.order-events.topic}")
	public void consume(String json) throws IOException {
		OrderStatusEvent event = objectMapper.readValue(json, OrderStatusEvent.class);
		if ("CONFIRMED".equals(event.status()) && event.cartUpdatedAt() != null) {
			// Redis atomically deduplicates an order event and deletes the cart. The event
			// is never applied for PENDING/FAILED orders or to a cart changed since checkout.
			cartRepository.deleteByUserIdOnce(
					event.customerId(), event.orderId(), event.cartUpdatedAt());
		}
	}
}
