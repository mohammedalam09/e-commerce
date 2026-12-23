package com.ecommerce.order.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.OrderEvent;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.OrderSagaCommand;
import com.ecommerce.order.dto.OrderSagaResult;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderByCustomerKey;
import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.repository.OrderByCustomerRepository;
import com.ecommerce.order.repository.OrderByIdRepository;
import com.fasterxml.jackson.databind.ObjectMapper;


@Service
public class OrderService {

	private static final Logger LOGGER = LoggerFactory.getLogger(OrderService.class);

	private final OrderByCustomerRepository ordersByCustomer;
	private final OrderByIdRepository ordersById;
	private final InventoryClient inventoryClient;
	private final KafkaTemplate<Object, Object> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final String inventoryServiceToken;
	private final String commandsTopic;
	private final String eventsTopic;

	public OrderService(
			OrderByCustomerRepository ordersByCustomer,
			OrderByIdRepository ordersById,
			InventoryClient inventoryClient,
			KafkaTemplate<Object, Object> kafkaTemplate,
			ObjectMapper objectMapper,
			@Value("${app.inventory.service-token}") String inventoryServiceToken,
			@Value("${app.saga.commands-topic}") String commandsTopic,
			@Value("${app.saga.events-topic}") String eventsTopic) {
		this.ordersByCustomer = ordersByCustomer;
		this.ordersById = ordersById;
		this.inventoryClient = inventoryClient;
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.inventoryServiceToken = inventoryServiceToken;
		this.commandsTopic = commandsTopic;
		this.eventsTopic = eventsTopic;
	}

	public OrderResponse place(
			UUID customerId,
			String customerEmail,
			UUID idempotencyKey,
			Instant cartUpdatedAt,
			PlaceOrderRequest request) {
		List<com.ecommerce.order.dto.OrderItemRequest> normalizedItems = normalizeItems(request);
		UUID orderId = idempotencyKey == null ? UUID.randomUUID() : idempotencyKey;
		Order existing = ordersById.findById(orderId).map(OrderById::toDomain).orElse(null);
		if (existing != null) {
			if (!existing.customerId().equals(customerId) || !sameRequestedItems(existing, normalizedItems)) {
				throw new IllegalArgumentException("Idempotency key has already been used");
			}
			return OrderResponse.from(existing);
		}

		List<OrderItem> pendingItems = normalizedItems.stream()
				.map(item -> new OrderItem(item.productId(), item.quantity(), null, null, null))
				.toList();
		Order order = Order.place(orderId, customerId, customerEmail, pendingItems, cartUpdatedAt);
		try {
			ordersById.save(new OrderById(order));
			ordersByCustomer.save(new OrderByCustomer(order));
		} catch (RuntimeException persistenceFailure) {
			try {
				ordersById.deleteById(order.id());
			} catch (RuntimeException cleanupFailure) {
				persistenceFailure.addSuppressed(cleanupFailure);
			}
			try {
				ordersByCustomer.deleteById(new OrderByCustomerKey(
						order.customerId(), order.createdAt(), order.id()));
			} catch (RuntimeException cleanupFailure) {
				persistenceFailure.addSuppressed(cleanupFailure);
			}
			throw persistenceFailure;
		}

		// Kafka publication is handled by the async recovery poller, so this HTTP thread
		// never waits on broker metadata, a send future, or an inventory response.
		return OrderResponse.from(order);
	}

	public List<OrderResponse> getAll(UUID customerId) {
		return ordersByCustomer.findLatest50ByCustomerId(customerId)
				.stream()
				.map(OrderByCustomer::toDomain)
				.map(OrderResponse::from)
				.toList();
	}

	public OrderResponse getById(UUID customerId, UUID orderId) {
		Order order = ordersById.findById(orderId)
				.map(OrderById::toDomain)
				.filter(existing -> existing.customerId().equals(customerId))
				.orElseThrow(OrderNotFoundException::new);
		return OrderResponse.from(order);
	}

	public OrderResponse cancel(UUID customerId, UUID orderId) {
		Order order = ordersById.findById(orderId)
				.map(OrderById::toDomain)
				.filter(existing -> existing.customerId().equals(customerId))
				.orElseThrow(OrderNotFoundException::new);
		Order cancelledOrder = order.cancel();
		inventoryClient.release(inventoryServiceToken, orderId);
		saveBothViews(cancelledOrder);
		return OrderResponse.from(cancelledOrder);
	}

	@KafkaListener(topics = "${app.saga.results-topic}")
	public void consumeSagaResult(String json) throws IOException {
		OrderSagaResult result = objectMapper.readValue(json, OrderSagaResult.class);
		Order order = ordersById.findById(result.orderId())
				.map(OrderById::toDomain)
				.orElse(null);
		if (order == null || !order.customerId().equals(result.customerId())) {
			LOGGER.warn("Ignoring saga result for an unknown order {}", result.orderId());
			return;
		}
		if (order.status() != OrderStatus.PENDING) {
			if (order.status() == OrderStatus.CONFIRMED) {
				publishOrderEvent(order);
			}
			return;
		}

		if ("CONFIRMED".equals(result.status())) {
			List<OrderItem> snapshots = result.items().stream()
					.map(item -> new OrderItem(
							item.productId(),
							item.quantity(),
							item.sku(),
							item.unitPrice(),
							item.currency()))
					.toList();
			validateReservationSnapshot(order, snapshots);
			completeReservation(order, snapshots);
			return;
		}
		if (!"FAILED".equals(result.status())) {
			throw new IllegalArgumentException("Unknown inventory saga result status");
		}

		Order failed = order.fail();
		try {
			saveBothViews(failed);
			publishOrderEvent(failed);
		} catch (RuntimeException persistenceFailure) {
			throw persistenceFailure;
		}
	}

	@Scheduled(
			fixedDelayString = "${app.saga.pending-republish-ms:10000}",
			initialDelayString = "${app.saga.pending-initial-delay-ms:1000}")
	public void republishPendingOrders() {
		ordersById.findByStatus(OrderStatus.PENDING)
				.forEach(row -> publishReservationCommand(row.toDomain()));
	}

	private void completeReservation(Order pending, List<OrderItem> snapshots) {
		Order confirmed = pending.confirm(snapshots);
		try {
			saveBothViews(confirmed);
		} catch (RuntimeException persistenceFailure) {
			// A Cassandra timeout can be ambiguous: the last write may have committed.
			// Check the authoritative by-ID row before compensating a committed order.
			Order stored = null;
			try {
				stored = ordersById.findById(pending.id())
						.map(OrderById::toDomain)
						.orElse(null);
			} catch (RuntimeException verificationFailure) {
				persistenceFailure.addSuppressed(verificationFailure);
			}
			if (stored != null
					&& stored.status() == OrderStatus.CONFIRMED
					&& stored.items().equals(snapshots)) {
				publishOrderEvent(stored);
				return;
			}
			// This is an idempotent Kafka command. Inventory releases a reservation at most once.
			publishCommand(new OrderSagaCommand(
					OrderSagaCommand.Operation.RELEASE,
					pending.id(),
					pending.customerId(),
					toCommandItems(pending)));
			throw persistenceFailure;
		}
		publishOrderEvent(confirmed);
	}

	private void saveBothViews(Order order) {
		ordersByCustomer.save(new OrderByCustomer(order));
		ordersById.save(new OrderById(order));
	}

	private void publishReservationCommand(Order order) {
		publishCommand(new OrderSagaCommand(
				OrderSagaCommand.Operation.RESERVE,
				order.id(),
				order.customerId(),
				toCommandItems(order)));
	}

	private List<OrderSagaCommand.Item> toCommandItems(Order order) {
		return order.items().stream()
				.map(item -> new OrderSagaCommand.Item(item.productId(), item.quantity()))
				.toList();
	}

	private void publishCommand(OrderSagaCommand command) {
		try {
			kafkaTemplate.send(
					commandsTopic,
					command.orderId().toString(),
					objectMapper.writeValueAsString(command))
					.whenComplete((ignored, failure) -> {
						if (failure != null) {
							LOGGER.warn("Saga command publication failed for order {}", command.orderId(), failure);
						}
					});
		} catch (IOException exception) {
			throw new IllegalStateException("Could not serialize order saga command", exception);
		}
	}

	private void publishOrderEvent(Order order) {
		try {
			kafkaTemplate.send(
					eventsTopic,
					order.id().toString(),
					objectMapper.writeValueAsString(
							new OrderEvent(
									order.id(), order.customerId(), order.status(), order.cartUpdatedAt())))
					.get(10, TimeUnit.SECONDS);
		} catch (Exception exception) {
			throw new IllegalStateException("Could not publish order status event", exception);
		}
	}

	private List<com.ecommerce.order.dto.OrderItemRequest> normalizeItems(PlaceOrderRequest request) {
		Map<UUID, Integer> quantities = new LinkedHashMap<>();
		try {
			request.items().forEach(item ->
					quantities.merge(item.productId(), item.quantity(), Math::addExact));
		} catch (ArithmeticException exception) {
			throw new IllegalArgumentException("Requested quantity exceeds supported range", exception);
		}
		return quantities.entrySet().stream()
				.map(entry -> new com.ecommerce.order.dto.OrderItemRequest(entry.getKey(), entry.getValue()))
				.toList();
	}

	private boolean sameRequestedItems(
			Order existing, List<com.ecommerce.order.dto.OrderItemRequest> requestedItems) {
		if (existing.items().size() != requestedItems.size()) {
			return false;
		}
		return requestedItems.stream().allMatch(requested ->
				existing.items().stream().anyMatch(item ->
						item.productId().equals(requested.productId())
								&& item.quantity() == requested.quantity()));
	}

	private void validateReservationSnapshot(Order order, List<OrderItem> snapshots) {
		if (snapshots.size() != order.items().size()
				|| order.items().stream().anyMatch(requested ->
						snapshots.stream().noneMatch(snapshot ->
								requested.productId().equals(snapshot.productId())
										&& requested.quantity() == snapshot.quantity()
										&& snapshot.sku() != null
										&& snapshot.unitPrice() != null
										&& snapshot.currency() != null))) {
			throw new IllegalArgumentException("Inventory reservation response does not match order items");
		}
	}
}
