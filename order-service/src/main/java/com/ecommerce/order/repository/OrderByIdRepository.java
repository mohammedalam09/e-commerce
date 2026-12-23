package com.ecommerce.order.repository;

import java.util.UUID;

import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Query;

import com.ecommerce.order.persistence.OrderById;
import com.ecommerce.order.entity.OrderStatus;

public interface OrderByIdRepository extends CassandraRepository<OrderById, UUID> {

	@Query("SELECT * FROM orders_by_id WHERE order_status = ?0 ALLOW FILTERING")
	java.util.List<OrderById> findByStatus(OrderStatus status);
}
