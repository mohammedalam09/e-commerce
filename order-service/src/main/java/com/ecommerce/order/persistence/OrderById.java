package com.ecommerce.order.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table("orders_by_id")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderById {

	@PrimaryKeyColumn(name = "order_id", type = PrimaryKeyType.PARTITIONED)
	private UUID orderId;

	@Column("customer_id")
	private UUID customerId;

	@Column("customer_email")
	private String customerEmail;

	@Column("order_status")
	private OrderStatus status;

	@Column("items")
	private List<OrderItemSnapshot> items;

	@Column("cart_updated_at")
	private Instant cartUpdatedAt;

	@Column("created_at")
	private Instant createdAt;

	public OrderById(Order order) {
		orderId = order.id();
		customerId = order.customerId();
		customerEmail = order.customerEmail();
		status = order.status();
		items = order.items().stream().map(OrderItemSnapshot::from).toList();
		cartUpdatedAt = order.cartUpdatedAt();
		createdAt = order.createdAt();
	}

	public Order toDomain() {
		return new Order(
				orderId,
				customerId,
				customerEmail,
				status,
				items.stream().map(OrderItemSnapshot::toDomain).toList(),
				cartUpdatedAt,
				createdAt);
	}
}
