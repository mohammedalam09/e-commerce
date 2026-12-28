package com.ecommerce.order.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;
import org.springframework.data.cassandra.core.mapping.Table;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderDeliveryAddress;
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

	@Column("delivery_address_id")
	private UUID deliveryAddressId;

	@Column("delivery_recipient_name")
	private String deliveryRecipientName;

	@Column("delivery_phone_number")
	private String deliveryPhoneNumber;

	@Column("delivery_address_line1")
	private String deliveryAddressLine1;

	@Column("delivery_address_line2")
	private String deliveryAddressLine2;

	@Column("delivery_city")
	private String deliveryCity;

	@Column("delivery_state_province")
	private String deliveryStateProvince;

	@Column("delivery_postal_code")
	private String deliveryPostalCode;

	@Column("delivery_country")
	private String deliveryCountry;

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
		OrderDeliveryAddress address = order.deliveryAddress();
		deliveryAddressId = address.addressId();
		deliveryRecipientName = address.recipientName();
		deliveryPhoneNumber = address.phoneNumber();
		deliveryAddressLine1 = address.addressLine1();
		deliveryAddressLine2 = address.addressLine2();
		deliveryCity = address.city();
		deliveryStateProvince = address.stateProvince();
		deliveryPostalCode = address.postalCode();
		deliveryCountry = address.country();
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
				new OrderDeliveryAddress(
						deliveryAddressId,
						deliveryRecipientName,
						deliveryPhoneNumber,
						deliveryAddressLine1,
						deliveryAddressLine2,
						deliveryCity,
						deliveryStateProvince,
						deliveryPostalCode,
						deliveryCountry),
				cartUpdatedAt,
				createdAt);
	}
}
