package com.ecommerce.order.persistence;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.cassandra.core.mapping.Column;
import org.springframework.data.cassandra.core.mapping.UserDefinedType;

import com.ecommerce.order.entity.OrderItem;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@UserDefinedType("order_item")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemSnapshot {

	@Column("product_id")
	private UUID productId;

	private int quantity;

	private String sku;

	@Column("unit_price")
	private BigDecimal unitPrice;

	private String currency;

	public static OrderItemSnapshot from(OrderItem item) {
		return new OrderItemSnapshot(
				item.productId(),
				item.quantity(),
				item.sku(),
				item.unitPrice(),
				item.currency());
	}

	public OrderItem toDomain() {
		return new OrderItem(productId, quantity, sku, unitPrice, currency);
	}
}
