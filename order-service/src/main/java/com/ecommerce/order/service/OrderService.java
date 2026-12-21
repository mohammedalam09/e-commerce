package com.ecommerce.order.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.dto.InventoryReservationRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.PlaceOrderRequest;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderByCustomerKey;
import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.repository.OrderByCustomerRepository;
import com.ecommerce.order.repository.OrderByIdRepository;

import feign.FeignException;

@Service
public class OrderService {

	private final OrderByCustomerRepository ordersByCustomer;
	private final OrderByIdRepository ordersById;
	private final InventoryClient inventoryClient;
	private final String inventoryServiceToken;

	public OrderService(
			OrderByCustomerRepository ordersByCustomer,
			OrderByIdRepository ordersById,
			InventoryClient inventoryClient,
			@Value("${app.inventory.service-token}") String inventoryServiceToken) {
		this.ordersByCustomer = ordersByCustomer;
		this.ordersById = ordersById;
		this.inventoryClient = inventoryClient;
		this.inventoryServiceToken = inventoryServiceToken;
	}

	public OrderResponse place(UUID customerId, String customerEmail, PlaceOrderRequest request) {
		UUID orderId = UUID.randomUUID();
		inventoryClient.reserve(inventoryServiceToken, new InventoryReservationRequest(
				orderId,
				request.items().stream()
						.map(item -> new InventoryReservationRequest.Item(
								item.productId(), item.quantity()))
						.toList()));
		Order order = Order.place(orderId, customerId, customerEmail, request);
		try {
			ordersById.save(new OrderById(order));
			ordersByCustomer.save(new OrderByCustomer(order));
			return OrderResponse.from(order);
		} catch (RuntimeException persistenceFailure) {
			compensateFailedPlacement(order, persistenceFailure);
			throw persistenceFailure;
		}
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
		ordersByCustomer.save(new OrderByCustomer(cancelledOrder));
		ordersById.save(new OrderById(cancelledOrder));
		return OrderResponse.from(cancelledOrder);
	}

	private void compensateFailedPlacement(Order order, RuntimeException persistenceFailure) {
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
		try {
			inventoryClient.release(inventoryServiceToken, order.id());
		} catch (FeignException compensationFailure) {
			persistenceFailure.addSuppressed(compensationFailure);
		}
	}
}
