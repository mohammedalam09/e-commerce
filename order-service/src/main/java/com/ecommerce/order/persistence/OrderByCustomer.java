package com.ecommerce.order.persistence;

import java.time.Instant;
import java.util.List;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderDeliveryAddress;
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

	@Column("delivery_address_id")
	private java.util.UUID deliveryAddressId;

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

	public OrderByCustomer(Order order) {
		key = new OrderByCustomerKey(order.customerId(), order.createdAt(), order.id());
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
	}

	public Order toDomain() {
		return new Order(
				key.getOrderId(),
				key.getCustomerId(),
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
				key.getCreatedAt());
	}
}
