package com.ecommerce.order.persistence;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.cassandra.core.cql.Ordering;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@PrimaryKeyClass
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderByCustomerKey implements Serializable {

	@PrimaryKeyColumn(name = "customer_id", ordinal = 0, type = PrimaryKeyType.PARTITIONED)
	private UUID customerId;

	@PrimaryKeyColumn(
			name = "created_at",
			ordinal = 1,
			type = PrimaryKeyType.CLUSTERED,
			ordering = Ordering.DESCENDING)
	private Instant createdAt;

	@PrimaryKeyColumn(
			name = "order_id",
			ordinal = 2,
			type = PrimaryKeyType.CLUSTERED,
			ordering = Ordering.DESCENDING)
	private UUID orderId;
}
