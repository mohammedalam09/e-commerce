package com.ecommerce.order.persistence;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.datastax.oss.driver.api.core.CqlIdentifier;
import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.type.UserDefinedType;

@Component
public class OrderItemTypeSchemaMigration implements ApplicationRunner {

	private final CqlSession session;
	private final String keyspaceName;

	public OrderItemTypeSchemaMigration(
			CqlSession session,
			@Value("${spring.cassandra.keyspace-name}") String keyspaceName) {
		this.session = session;
		this.keyspaceName = keyspaceName;
	}

	@Override
	public void run(ApplicationArguments args) {
		CqlIdentifier keyspaceId = CqlIdentifier.fromCql(keyspaceName);
		var userType = session.getMetadata()
				.getKeyspace(keyspaceId)
				.flatMap(keyspace -> keyspace.getUserDefinedType("order_item"))
				.orElseThrow(() -> new IllegalStateException(
						"Missing Cassandra user-defined type: order_item"));

		addFieldIfMissing(keyspaceId, userType, "sku", "text");
		addFieldIfMissing(keyspaceId, userType, "unit_price", "decimal");
		addFieldIfMissing(keyspaceId, userType, "currency", "text");
		addColumnIfMissing(keyspaceId, "orders_by_id");
		addColumnIfMissing(keyspaceId, "orders_by_customer");
	}

	private void addFieldIfMissing(
			CqlIdentifier keyspaceId,
			UserDefinedType userType,
			String fieldName,
			String cqlType) {
		CqlIdentifier fieldId = CqlIdentifier.fromCql(fieldName);
		if (!userType.getFieldNames().contains(fieldId)) {
			session.execute("ALTER TYPE " + keyspaceId.asCql(true)
					+ ".order_item ADD " + fieldId.asCql(true) + " " + cqlType);
		}
	}

	private void addColumnIfMissing(CqlIdentifier keyspaceId, String tableName) {
		CqlIdentifier tableId = CqlIdentifier.fromCql(tableName);
		CqlIdentifier columnId = CqlIdentifier.fromCql("cart_updated_at");
		var table = session.getMetadata()
				.getKeyspace(keyspaceId)
				.flatMap(keyspace -> keyspace.getTable(tableId))
				.orElseThrow(() -> new IllegalStateException(
						"Missing Cassandra table: " + tableName));
		if (table.getColumn(columnId).isEmpty()) {
			session.execute("ALTER TABLE " + keyspaceId.asCql(true)
					+ "." + tableId.asCql(true)
					+ " ADD " + columnId.asCql(true) + " timestamp");
		}
	}
}
