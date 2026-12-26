package com.ecommerce.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.data.cassandra.core.CassandraTemplate;
import org.springframework.data.cassandra.core.EntityWriteResult;
import org.springframework.data.cassandra.core.InsertOptions;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.OrderSagaResult;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.dto.CheckoutPaymentMethod;
import com.ecommerce.order.dto.ShippingDestination;
import com.ecommerce.order.entity.OrderSagaStage;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.repository.OrderByCustomerRepository;
import com.ecommerce.order.repository.OrderByIdRepository;
import com.ecommerce.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class OrderServiceTests {

	@Mock
	private OrderByCustomerRepository ordersByCustomer;

	@Mock
	private OrderByIdRepository ordersById;

	@Mock
	private CassandraTemplate cassandraTemplate;

	@Mock
	private EntityWriteResult<OrderById> insertResult;

	@Mock
	private InventoryClient inventoryClient;

	@Mock
	private KafkaTemplate<Object, Object> kafkaTemplate;

	private OrderService orderService;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		orderService = new OrderService(
				ordersByCustomer,
				ordersById,
				cassandraTemplate,
				inventoryClient,
				kafkaTemplate,
				objectMapper,
				"internal-service-token",
				"orders.commands",
				"orders.events",
				org.springframework.web.client.RestClient.builder());
	}

	@Test
	void placementPersistsPendingOrderWithoutWaitingForKafka() {
		UUID customerId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		PlaceOrderRequest request = new PlaceOrderRequest(
				List.of(new OrderItemRequest(productId, 2)),
				CheckoutPaymentMethod.UPI,
				new ShippingDestination("Buyer", "1234567890", "1 Main St",
						"Pune", "MH", "India", "411001"));
		when(cassandraTemplate.insert(any(OrderById.class), any(InsertOptions.class)))
				.thenReturn(insertResult);
		when(insertResult.wasApplied()).thenReturn(true);

		var response = orderService.place(customerId, "buyer@example.com", null, null, request);

		assertEquals(OrderStatus.PENDING, response.status());
		assertEquals(2, response.items().get(0).quantity());
		assertEquals(null, response.items().get(0).unitPrice());
		ArgumentCaptor<OrderById> orderCaptor = forClass(OrderById.class);
		verify(cassandraTemplate).insert(orderCaptor.capture(), any(InsertOptions.class));
		assertEquals(OrderStatus.PENDING, orderCaptor.getValue().getStatus());
		assertEquals(null, orderCaptor.getValue().getItems().get(0).getSku());
		verify(ordersByCustomer).save(any(OrderByCustomer.class));
		verifyNoInteractions(kafkaTemplate);
	}

	@Test
	void concurrentReuseOfIdempotencyKeyCannotReplaceTheOriginalOrder() {
		UUID customerId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		UUID originalProductId = UUID.randomUUID();
		Order original = Order.place(
				orderId,
				customerId,
				"buyer@example.com",
				List.of(new OrderItem(originalProductId, 1, null, null, null)),
				"UPI",
				new ShippingDestination("Buyer", "1234567890", "1 Main St",
						"Pune", "MH", "India", "411001"),
				null);
		PlaceOrderRequest conflictingRequest = new PlaceOrderRequest(
				List.of(new OrderItemRequest(UUID.randomUUID(), 1)),
				CheckoutPaymentMethod.UPI,
				original.shippingDestination());
		when(ordersById.findById(orderId))
				.thenReturn(Optional.empty(), Optional.of(new OrderById(original)));
		when(cassandraTemplate.insert(any(OrderById.class), any(InsertOptions.class)))
				.thenReturn(insertResult);
		when(insertResult.wasApplied()).thenReturn(false);

		assertThrows(IllegalArgumentException.class, () -> orderService.place(
				customerId, "buyer@example.com", orderId, null, conflictingRequest));

		verify(cassandraTemplate).insert(any(OrderById.class), any(InsertOptions.class));
		verifyNoInteractions(ordersByCustomer);
	}

	@Test
	void inventorySagaSnapshotIsPersistedBeforePaymentAuthorization() throws Exception {
		UUID customerId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		Order pending = Order.place(
				orderId,
				customerId,
				"buyer@example.com",
				List.of(new OrderItem(productId, 2, null, null, null)),
				"UPI",
				new ShippingDestination("Buyer", "1234567890", "1 Main St",
						"Pune", "MH", "India", "411001"),
				null);
		when(ordersById.findById(orderId)).thenReturn(Optional.of(new OrderById(pending)));
		when(kafkaTemplate.send(anyString(), anyString(), anyString()))
				.thenReturn(CompletableFuture.completedFuture(null));

		orderService.consumeSagaResult(objectMapper.writeValueAsString(new OrderSagaResult(
				orderId,
				customerId,
				"CONFIRMED",
				List.of(new OrderSagaResult.Item(
						productId, 2, "SKU-123", new BigDecimal("19.99"), "USD")),
				null)));

		ArgumentCaptor<OrderById> idView = forClass(OrderById.class);
		ArgumentCaptor<OrderByCustomer> customerView = forClass(OrderByCustomer.class);
		verify(ordersById).save(idView.capture());
		verify(ordersByCustomer).save(customerView.capture());
		assertEquals(OrderStatus.PENDING, idView.getValue().getStatus());
		assertEquals(OrderSagaStage.PAYMENT_AUTHORIZATION, idView.getValue().getSagaStage());
		assertEquals("SKU-123", idView.getValue().getItems().get(0).getSku());
		assertEquals(new BigDecimal("19.99"), idView.getValue().getItems().get(0).getUnitPrice());
		assertEquals("USD", customerView.getValue().getItems().get(0).getCurrency());
		verify(kafkaTemplate).send(anyString(), anyString(), anyString());
	}

	@Test
	void customerHistoryFetchesOnlyTheFirst50Records() {
		UUID customerId = UUID.randomUUID();
		when(ordersByCustomer.findLatest50ByCustomerId(customerId)).thenReturn(List.of());

		assertEquals(List.of(), orderService.getAll(customerId));

		verify(ordersByCustomer).findLatest50ByCustomerId(customerId);
	}
}
