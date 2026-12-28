package com.ecommerce.inventory.kafka;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.ecommerce.inventory.dto.OrderSagaCommand;
import com.ecommerce.inventory.dto.OrderSagaResult;
import com.ecommerce.inventory.exception.InsufficientStockException;
import com.ecommerce.inventory.exception.InventoryNotFoundException;
import com.ecommerce.inventory.service.InventoryService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class OrderSagaListener {

	private final InventoryService inventoryService;
	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final String resultsTopic;

	public OrderSagaListener(
			InventoryService inventoryService,
			KafkaTemplate<String, String> kafkaTemplate,
			ObjectMapper objectMapper,
			@Value("${app.saga.results-topic}") String resultsTopic) {
		this.inventoryService = inventoryService;
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.resultsTopic = resultsTopic;
	}

	@KafkaListener(topics = "${app.saga.commands-topic}")
	public void consume(String json) throws IOException {
		OrderSagaCommand command = objectMapper.readValue(json, OrderSagaCommand.class);
		switch (command.operation()) {
			case RESERVE -> reserve(command);
			case RELEASE -> inventoryService.releaseOrderReservations(command.orderId());
			case CONFIRM -> inventoryService.confirmOrderReservations(command.orderId());
		}
	}

	private void reserve(OrderSagaCommand command) {
		try {
			inventoryService.reserveOrder(command.orderId(), command.items());
			publish(new OrderSagaResult(
					command.orderId(),
					command.customerId(),
					"CONFIRMED",
					toResultItems(command),
					null));
		} catch (InsufficientStockException | InventoryNotFoundException exception) {
			publish(new OrderSagaResult(
					command.orderId(),
					command.customerId(),
					"FAILED",
					toResultItems(command),
					exception.getMessage()));
		}
	}

	private java.util.List<OrderSagaResult.Item> toResultItems(OrderSagaCommand command) {
		return command.items().stream()
				.map(item -> new OrderSagaResult.Item(
						item.productId(), item.quantity(), item.sku(), item.unitPrice(), item.currency()))
				.toList();
	}

	private void publish(OrderSagaResult result) {
		try {
			kafkaTemplate.send(resultsTopic, result.orderId().toString(), objectMapper.writeValueAsString(result))
					.get(10, TimeUnit.SECONDS);
		} catch (Exception exception) {
			throw new IllegalStateException("Could not publish inventory saga result", exception);
		}
	}
}
