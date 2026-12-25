package com.ecommerce.product.cdc;

import java.io.IOException;
import java.util.UUID;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class InventoryProductCdcListener {

	private final ObjectMapper objectMapper;
	private final ProductRepository productRepository;

	@KafkaListener(topics = "${app.cdc.topic}")
	public void consume(String event) throws IOException {
		if (event == null) {
			return;
		}

		JsonNode message = objectMapper.readTree(event);
		JsonNode envelope = message.has("payload") && message.path("payload").isObject()
				? message.path("payload")
				: message;
		JsonNode after = envelope.path("after");
		if (after.isMissingNode() || after.isNull()) {
			JsonNode before = envelope.path("before");
			if (before.isMissingNode() || before.isNull()) {
				throw new IllegalArgumentException("Inventory CDC event has neither an after nor before row");
			}
			productRepository.deleteById(UUID.fromString(before.path("id").asText()));
			return;
		}

		Product product = Product.fromCdc(after);
		if (product.isActive()) {
			productRepository.save(product);
		} else {
			productRepository.deleteById(product.getId());
		}
	}
}
