package com.ecommerce.order.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.cassandra.core.CassandraTemplate;
import org.springframework.data.cassandra.core.EntityWriteResult;
import org.springframework.data.cassandra.core.InsertOptions;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.OrderEvent;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.OrderSagaCommand;
import com.ecommerce.order.dto.OrderSagaResult;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.dto.CheckoutParticipantRequests;
import com.ecommerce.order.entity.OrderSagaStage;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.exception.OrderCannotBeCancelledException;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.repository.OrderByCustomerRepository;
import com.ecommerce.order.repository.OrderByIdRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;


@Service
public class OrderService {

	private static final Logger LOGGER = LoggerFactory.getLogger(OrderService.class);

	private final OrderByCustomerRepository ordersByCustomer;
	private final OrderByIdRepository ordersById;
	private final CassandraTemplate cassandraTemplate;
	private final InventoryClient inventoryClient;
	private final KafkaTemplate<Object, Object> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final String inventoryServiceToken;
	private final String commandsTopic;
	private final String eventsTopic;
	private final RestClient restClient;
	private final ConcurrentHashMap<UUID, Object> orderLocks = new ConcurrentHashMap<>();

	public OrderService(
			OrderByCustomerRepository ordersByCustomer,
			OrderByIdRepository ordersById,
			CassandraTemplate cassandraTemplate,
			InventoryClient inventoryClient,
			KafkaTemplate<Object, Object> kafkaTemplate,
			ObjectMapper objectMapper,
			@Value("${app.inventory.service-token}") String inventoryServiceToken,
			@Value("${app.saga.commands-topic}") String commandsTopic,
			@Value("${app.saga.events-topic}") String eventsTopic,
			RestClient.Builder restClientBuilder) {
		this.ordersByCustomer = ordersByCustomer;
		this.ordersById = ordersById;
		this.cassandraTemplate = cassandraTemplate;
		this.inventoryClient = inventoryClient;
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.inventoryServiceToken = inventoryServiceToken;
		this.commandsTopic = commandsTopic;
		this.eventsTopic = eventsTopic;
		this.restClient = restClientBuilder.build();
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
			if (!matchesIdempotentRequest(existing, customerId, normalizedItems, request)) {
				throw new IllegalArgumentException("Idempotency key has already been used");
			}
			ordersByCustomer.save(new OrderByCustomer(existing));
			return OrderResponse.from(existing);
		}

		List<OrderItem> pendingItems = normalizedItems.stream()
				.map(item -> new OrderItem(item.productId(), item.quantity(), null, null, null))
				.toList();
		Order order = Order.place(orderId, customerId, customerEmail, pendingItems,
				request.paymentMethod().name(), request.shippingDestination(), cartUpdatedAt);
		EntityWriteResult<OrderById> insertResult = cassandraTemplate.insert(
				new OrderById(order),
				InsertOptions.builder().withIfNotExists().build());
		if (!insertResult.wasApplied()) {
			Order concurrentOrder = ordersById.findById(orderId)
					.map(OrderById::toDomain)
					.orElseThrow(() -> new IllegalStateException(
							"Idempotent order insert was rejected but the existing order could not be read"));
			if (!matchesIdempotentRequest(concurrentOrder, customerId, normalizedItems, request)) {
				throw new IllegalArgumentException("Idempotency key has already been used");
			}
			ordersByCustomer.save(new OrderByCustomer(concurrentOrder));
			return OrderResponse.from(concurrentOrder);
		}
		ordersByCustomer.save(new OrderByCustomer(order));

		// Kafka publication is handled by the async recovery poller, so this HTTP thread
		// never waits on broker metadata, a send future, or an inventory response.
		return OrderResponse.from(order);
	}

	private boolean matchesIdempotentRequest(
			Order existing,
			UUID customerId,
			List<com.ecommerce.order.dto.OrderItemRequest> normalizedItems,
			PlaceOrderRequest request) {
		return existing.customerId().equals(customerId)
				&& sameRequestedItems(existing, normalizedItems)
				&& request.paymentMethod().name().equals(existing.paymentMethod())
				&& request.shippingDestination().equals(existing.shippingDestination());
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
		if (order.status() == OrderStatus.CANCELLED) return OrderResponse.from(order);
		synchronized (orderLocks.computeIfAbsent(order.id(), ignored -> new Object())) {
			Order latest = ordersById.findById(order.id()).map(OrderById::toDomain).orElseThrow();
			if (latest.status() == OrderStatus.CANCELLED) return OrderResponse.from(latest);
			latest.cancel(); // validate that this is still a cancellable, confirmed order
			Order cancelling = latest.withStage(OrderSagaStage.CANCEL_SHIPMENT);
			saveBothViews(cancelling);
			advanceCancellation(cancelling);
		}
		Order cancelledOrder = ordersById.findById(orderId).map(OrderById::toDomain).orElseThrow();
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
			if (order.status() == OrderStatus.CONFIRMED
					&& order.sagaStage() == OrderSagaStage.NOTIFICATION_PENDING) finalizeConfirmedOrder(order);
			return;
		}
		if (order.sagaStage() != OrderSagaStage.RESERVING) {
			// Duplicate reservation replies must not move a saga backwards after payment
			// or compensation has started.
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
			try {
				validateReservationSnapshot(order, snapshots);
			} catch (IllegalArgumentException invalidSnapshot) {
				synchronized (orderLocks.computeIfAbsent(order.id(), ignored -> new Object())) {
					Order compensating = order.withStage(OrderSagaStage.COMPENSATE_INVENTORY);
					saveBothViews(compensating);
					advanceSaga(compensating);
				}
				return;
			}
			synchronized (orderLocks.computeIfAbsent(order.id(), ignored -> new Object())) {
				Order advanced = order.withItemsAndStage(snapshots, OrderSagaStage.PAYMENT_AUTHORIZATION);
				saveBothViews(advanced);
				advanceSaga(advanced);
			}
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
				.forEach(row -> {
					Order order = row.toDomain();
					synchronized (orderLocks.computeIfAbsent(order.id(), ignored -> new Object())) {
						if (order.sagaStage() == OrderSagaStage.RESERVING) {
							publishReservationCommand(order);
						} else {
							advanceSaga(order);
						}
					}
				});
	}

	@Scheduled(fixedDelayString = "${app.saga.pending-republish-ms:10000}",
			initialDelayString = "${app.saga.pending-initial-delay-ms:1000}")
	public void retryConfirmedOrderNotifications() {
		ordersById.findByStatus(OrderStatus.CONFIRMED)
				.forEach(row -> {
					synchronized (orderLocks.computeIfAbsent(row.getOrderId(), ignored -> new Object())) {
						Order order = ordersById.findById(row.getOrderId())
								.map(OrderById::toDomain).orElse(null);
						if (order == null || order.status() != OrderStatus.CONFIRMED) return;
						try {
							if (order.sagaStage() == OrderSagaStage.CANCEL_SHIPMENT
									|| order.sagaStage() == OrderSagaStage.CANCEL_PAYMENT
									|| order.sagaStage() == OrderSagaStage.CANCEL_INVENTORY) {
								advanceCancellation(order);
							} else if (order.sagaStage() == OrderSagaStage.NOTIFICATION_PENDING) {
								finalizeConfirmedOrder(order);
							}
						} catch (RuntimeException failure) {
							LOGGER.warn("Could not publish confirmation for order {}", order.id());
						}
					}
				});
	}

	private void advanceSaga(Order current) {
		Order order = ordersById.findById(current.id()).map(OrderById::toDomain).orElse(current);
		if (order.status() != OrderStatus.PENDING) return;
		try {
			switch (order.sagaStage()) {
				case PAYMENT_AUTHORIZATION -> {
					var payment = callAuthorize(order);
					if ("DECLINED".equals(payment.status())) {
						saveBothViews(order.withStage(OrderSagaStage.COMPENSATE_SHIPMENT));
					} else if ("AUTHORIZED".equals(payment.status())
							|| "CAPTURED".equals(payment.status())
							|| "SUCCESS".equals(payment.status())) {
						saveBothViews(order.withStage(OrderSagaStage.PAYMENT_CAPTURE));
					} else {
						throw new IllegalArgumentException("Payment authorization returned an invalid state");
					}
					advanceSaga(ordersById.findById(order.id()).map(OrderById::toDomain).orElseThrow());
				}
				case PAYMENT_CAPTURE -> {
					callPayment(order, "capture");
					saveBothViews(order.withStage(OrderSagaStage.INVENTORY_FULFILLMENT));
					advanceSaga(order.withStage(OrderSagaStage.INVENTORY_FULFILLMENT));
				}
				case INVENTORY_FULFILLMENT -> {
					inventoryClient.fulfill(inventoryServiceToken, order.id());
					saveBothViews(order.withStage(OrderSagaStage.SHIPMENT_CREATION));
					advanceSaga(order.withStage(OrderSagaStage.SHIPMENT_CREATION));
				}
				case SHIPMENT_CREATION -> {
					createShipment(order);
					Order confirmed = order.confirm(order.items());
					saveBothViews(confirmed);
					finalizeConfirmedOrder(confirmed);
				}
				case COMPENSATE_SHIPMENT -> {
					cancelShipment(order);
					saveBothViews(order.withStage(OrderSagaStage.COMPENSATE_PAYMENT));
					advanceSaga(order.withStage(OrderSagaStage.COMPENSATE_PAYMENT));
				}
				case COMPENSATE_PAYMENT -> {
					callPayment(order, "compensate");
					saveBothViews(order.withStage(OrderSagaStage.COMPENSATE_INVENTORY));
					advanceSaga(order.withStage(OrderSagaStage.COMPENSATE_INVENTORY));
				}
				case COMPENSATE_INVENTORY, COMPENSATE_RELEASE -> {
					inventoryClient.compensate(inventoryServiceToken, order.id());
					Order failed = order.fail();
					saveBothViews(failed);
					publishOrderEvent(failed);
				}
				case RESERVING -> publishReservationCommand(order);
				case COMPLETE, COMPENSATE_COMPLETE, NOTIFICATION_PENDING,
						CANCEL_SHIPMENT, CANCEL_PAYMENT, CANCEL_INVENTORY -> { }
			}
		} catch (RestClientResponseException participantRejection) {
			if (participantRejection.getStatusCode().is4xxClientError()
					&& !isCompensationStage(order.sagaStage())) {
				beginCompensation(order);
			} else {
				LOGGER.warn("Checkout saga will retry order {} at stage {} after participant HTTP {}",
						order.id(), order.sagaStage(), participantRejection.getStatusCode().value());
			}
		} catch (FeignException participantRejection) {
			if (participantRejection.status() >= 400 && participantRejection.status() < 500
					&& !isCompensationStage(order.sagaStage())) {
				beginCompensation(order);
			} else {
				LOGGER.warn("Checkout saga will retry order {} at stage {} after inventory HTTP {}",
						order.id(), order.sagaStage(), participantRejection.status());
			}
		} catch (IllegalArgumentException invalidCheckoutState) {
			if (!isCompensationStage(order.sagaStage())) {
				beginCompensation(order);
			} else {
				throw invalidCheckoutState;
			}
		} catch (RuntimeException failure) {
			LOGGER.warn("Checkout saga will retry order {} at stage {} after {}",
					order.id(), order.sagaStage(), failure.getClass().getSimpleName());
		}
	}

	private void advanceCancellation(Order current) {
		Order order = ordersById.findById(current.id()).map(OrderById::toDomain).orElse(current);
		try {
			switch (order.sagaStage()) {
				case CANCEL_SHIPMENT -> {
					cancelShipment(order);
					Order next = order.withStage(OrderSagaStage.CANCEL_PAYMENT);
					saveBothViews(next);
					advanceCancellation(next);
				}
				case CANCEL_PAYMENT -> {
					callPayment(order, "compensate");
					Order next = order.withStage(OrderSagaStage.CANCEL_INVENTORY);
					saveBothViews(next);
					advanceCancellation(next);
				}
				case CANCEL_INVENTORY -> {
					inventoryClient.compensate(inventoryServiceToken, order.id());
					Order cancelled = order.cancel();
					saveBothViews(cancelled);
					publishOrderEvent(cancelled);
				}
				default -> { }
			}
		} catch (RestClientResponseException participantRejection) {
			if (order.sagaStage() == OrderSagaStage.CANCEL_SHIPMENT
					&& participantRejection.getStatusCode().is4xxClientError()) {
				saveBothViews(order.withStage(OrderSagaStage.COMPLETE));
				throw new OrderCannotBeCancelledException(
						"Shipment has progressed and can no longer be cancelled");
			}
			LOGGER.warn("Cancellation saga will retry order {} at stage {} after participant HTTP {}",
					order.id(), order.sagaStage(), participantRejection.getStatusCode().value());
		} catch (RuntimeException failure) {
			LOGGER.warn("Cancellation saga will retry order {} at stage {} after {}",
					order.id(), order.sagaStage(), failure.getClass().getSimpleName());
		}
	}

	private boolean isCompensationStage(OrderSagaStage stage) {
		return stage == OrderSagaStage.COMPENSATE_SHIPMENT
				|| stage == OrderSagaStage.COMPENSATE_PAYMENT
				|| stage == OrderSagaStage.COMPENSATE_INVENTORY
				|| stage == OrderSagaStage.COMPENSATE_RELEASE;
	}

	private void beginCompensation(Order order) {
		Order compensating = order.withStage(OrderSagaStage.COMPENSATE_SHIPMENT);
		saveBothViews(compensating);
		advanceSaga(compensating);
	}

	private CheckoutParticipantRequests.PaymentResult callAuthorize(Order order) {
		BigDecimal amount = order.items().stream()
				.map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		String currency = order.items().getFirst().currency();
		if (order.items().stream().anyMatch(item -> !currency.equals(item.currency())))
			throw new IllegalArgumentException("Mixed currencies are not supported in one checkout");
		return restClient.post()
				.uri("http://PAYMENT-SERVICE/internal/payments/orders/{orderId}/authorize", order.id())
				.header("X-Service-Token", inventoryServiceToken)
				.body(new CheckoutParticipantRequests.AuthorizePayment(
						order.customerId(), amount, order.paymentMethod(), currency))
				.retrieve().body(CheckoutParticipantRequests.PaymentResult.class);
	}

	private void callPayment(Order order, String action) {
		restClient.post()
				.uri("http://PAYMENT-SERVICE/internal/payments/orders/{orderId}/{action}", order.id(), action)
				.header("X-Service-Token", inventoryServiceToken)
				.retrieve().toBodilessEntity();
	}

	private void createShipment(Order order) {
		var destination = order.shippingDestination();
		var request = new CheckoutParticipantRequests.ShippingRequest(order.customerId(),
				new CheckoutParticipantRequests.Destination(order.id(), destination.recipientName(),
						destination.phoneNumber(), destination.addressLine1(), destination.city(),
						destination.state(), destination.country(), destination.postalCode()));
		restClient.post().uri("http://SHIPPING-SERVICE/internal/shipping/orders/{orderId}/shipment", order.id())
				.header("X-Service-Token", inventoryServiceToken).body(request).retrieve().toBodilessEntity();
	}

	private void cancelShipment(Order order) {
		restClient.post().uri("http://SHIPPING-SERVICE/internal/shipping/orders/{orderId}/cancel", order.id())
				.header("X-Service-Token", inventoryServiceToken).retrieve().toBodilessEntity();
	}

	private void finalizeConfirmedOrder(Order order) {
		publishOrderEvent(order);
		if (enqueueOrderNotification(order)) {
			saveBothViews(order.withStage(OrderSagaStage.COMPLETE));
		}
	}

	private boolean enqueueOrderNotification(Order order) {
		try {
			restClient.post().uri("http://NOTIFICATION-SERVICE/internal/notifications/orders/confirmed")
					.header("X-Service-Token", inventoryServiceToken)
					.body(new CheckoutParticipantRequests.OrderNotification(
							order.id(), order.customerId(), order.customerEmail()))
					.retrieve().toBodilessEntity();
			return true;
		} catch (RuntimeException failure) {
			// The order is already committed. Retrying its Kafka result or an explicit retry
			// never rolls back inventory/payment; Notification Service deduplicates by order ID.
			LOGGER.warn("Could not enqueue confirmation notification for order {}", order.id());
			return false;
		}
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
