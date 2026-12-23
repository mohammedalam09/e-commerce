package com.ecommerce.inventory.service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.inventory.dto.OrderSagaCommand;
import com.ecommerce.inventory.dto.OrderSagaResult;
import com.ecommerce.inventory.dto.ReservationItemRequest;
import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.entity.InsufficientInventoryException;
import com.ecommerce.inventory.exception.InventoryConflictException;
import com.ecommerce.inventory.exception.InventoryProductNotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.saga.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class OrderSagaListener {

	private final InventoryService inventoryService;
	private final KafkaTemplate<Object, Object> kafkaTemplate;
	private final ObjectMapper objectMapper;

	@Value("${app.saga.results-topic}")
	private String resultsTopic;

	@KafkaListener(topics = "${app.saga.commands-topic}")
	public void consume(String json) throws IOException {
		OrderSagaCommand command = objectMapper.readValue(json, OrderSagaCommand.class);
		if (command.operation() == OrderSagaCommand.Operation.RELEASE) {
			inventoryService.release(command.orderId());
			publish(new OrderSagaResult(
					command.orderId(),
					command.customerId(),
					"FAILED",
					List.of(),
					null));
			return;
		}

		try {
			var reservation = inventoryService.reserve(new ReservationRequest(
					command.orderId(),
					command.items().stream()
							.map(item -> new ReservationItemRequest(item.productId(), item.quantity()))
							.toList()));
			publish(new OrderSagaResult(
					command.orderId(),
					command.customerId(),
					"CONFIRMED",
					reservation.items().stream()
							.map(item -> new OrderSagaResult.Item(
									item.productId(),
									item.quantity(),
									item.sku(),
									item.unitPrice(),
									item.currency()))
							.toList(),
					null));
		} catch (InsufficientInventoryException
				| InventoryProductNotFoundException
				| InventoryConflictException
				| IllegalArgumentException businessFailure) {
			publish(new OrderSagaResult(
					command.orderId(),
					command.customerId(),
					"FAILED",
					List.of(),
					businessFailure.getMessage()));
		}
	}

	private void publish(OrderSagaResult result) throws IOException {
		try {
			kafkaTemplate.send(
					resultsTopic,
					result.orderId().toString(),
					objectMapper.writeValueAsString(result))
					.get(10, TimeUnit.SECONDS);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while publishing inventory saga result", exception);
		} catch (java.util.concurrent.ExecutionException
				| java.util.concurrent.TimeoutException exception) {
			throw new IllegalStateException("Could not publish inventory saga result", exception);
		}
	}
}
