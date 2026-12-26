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
import com.ecommerce.order.entity.OrderSagaStage;
import com.ecommerce.order.dto.ShippingDestination;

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

	@Column("payment_method")
	private String paymentMethod;

	@Column("recipient_name")
	private String recipientName;
	@Column("phone_number")
	private String phoneNumber;
	@Column("address_line1")
	private String addressLine1;
	@Column("shipping_city")
	private String shippingCity;
	@Column("shipping_state")
	private String shippingState;
	@Column("shipping_country")
	private String shippingCountry;
	@Column("postal_code")
	private String postalCode;
	@Column("saga_stage")
	private OrderSagaStage sagaStage;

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
		paymentMethod = order.paymentMethod();
		if (order.shippingDestination() != null) {
			recipientName = order.shippingDestination().recipientName();
			phoneNumber = order.shippingDestination().phoneNumber();
			addressLine1 = order.shippingDestination().addressLine1();
			shippingCity = order.shippingDestination().city();
			shippingState = order.shippingDestination().state();
			shippingCountry = order.shippingDestination().country();
			postalCode = order.shippingDestination().postalCode();
		}
		sagaStage = order.sagaStage();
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
				paymentMethod,
				recipientName == null ? null : new ShippingDestination(recipientName, phoneNumber, addressLine1,
						shippingCity, shippingState, shippingCountry, postalCode),
				sagaStage,
				cartUpdatedAt,
				createdAt);
	}
}
