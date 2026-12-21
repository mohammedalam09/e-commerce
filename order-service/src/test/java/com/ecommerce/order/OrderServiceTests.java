package com.ecommerce.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.InventoryReservationRequest;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.entity.OrderStatus;
import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.repository.OrderByCustomerRepository;
import com.ecommerce.order.repository.OrderByIdRepository;
import com.ecommerce.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderServiceTests {

	private static final String SERVICE_TOKEN = "internal-service-token";

	@Mock
	private OrderByCustomerRepository ordersByCustomer;

	@Mock
	private OrderByIdRepository ordersById;

	@Mock
	private InventoryClient inventoryClient;

	private OrderService orderService;

	@BeforeEach
	void setUp() {
		orderService = new OrderService(
				ordersByCustomer, ordersById, inventoryClient, SERVICE_TOKEN);
	}

	@Test
	void placesOrderIntoBothCassandraViews() {
		UUID customerId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();
		PlaceOrderRequest request = new PlaceOrderRequest(
				List.of(new OrderItemRequest(productId, 2)));

		var response = orderService.place(customerId, "buyer@example.com", request);

		assertEquals(OrderStatus.PENDING, response.status());
		assertEquals(2, response.items().get(0).quantity());
		verify(inventoryClient).reserve(
				org.mockito.ArgumentMatchers.eq(SERVICE_TOKEN),
				any(InventoryReservationRequest.class));
		verify(ordersById).save(any(OrderById.class));
		verify(ordersByCustomer).save(any(OrderByCustomer.class));
	}

	@Test
	void customerHistoryFetchesOnlyTheFirst50Records() {
		UUID customerId = UUID.randomUUID();
		when(ordersByCustomer.findLatest50ByCustomerId(customerId)).thenReturn(List.of());

		assertEquals(List.of(), orderService.getAll(customerId));

		verify(ordersByCustomer).findLatest50ByCustomerId(customerId);
	}
}
