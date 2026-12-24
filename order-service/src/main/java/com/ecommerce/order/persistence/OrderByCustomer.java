package com.ecommerce.order.persistence;

import java.time.Instant;
import java.util.List;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Table("orders_by_customer")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderByCustomer {

	@PrimaryKey
	private OrderByCustomerKey key;

	@Column("customer_email")
	private String customerEmail;

	@Column("order_status")
	private OrderStatus status;

	@Column("items")
	private List<OrderItemSnapshot> items;

	@Column("cart_updated_at")
	private Instant cartUpdatedAt;

	public OrderByCustomer(Order order) {
		key = new OrderByCustomerKey(order.customerId(), order.createdAt(), order.id());
		customerEmail = order.customerEmail();
		status = order.status();
		items = order.items().stream().map(OrderItemSnapshot::from).toList();
		cartUpdatedAt = order.cartUpdatedAt();
	}

	public Order toDomain() {
		return new Order(
				key.getOrderId(),
				key.getCustomerId(),
				customerEmail,
				status,
				items.stream().map(OrderItemSnapshot::toDomain).toList(),
				cartUpdatedAt,
				key.getCreatedAt());
	}
}
