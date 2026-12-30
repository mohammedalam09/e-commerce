package com.ecommerce.order;

import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.data.cassandra.core.convert.MappingCassandraConverter;
import org.springframework.data.cassandra.core.convert.Where;

import com.ecommerce.order.persistence.OrderById;

class OrderByIdMappingTests {

	@Test
	void buildsWhereClauseFromOrderId() {
		MappingCassandraConverter converter = new MappingCassandraConverter();
		converter.afterPropertiesSet();
		var entity = converter.getMappingContext().getRequiredPersistentEntity(OrderById.class);

		assertThatCode(() -> converter.write(UUID.randomUUID(), new Where(), entity))
				.doesNotThrowAnyException();
	}
}
