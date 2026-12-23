package com.ecommerce.order.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.cassandra.repository.CassandraRepository;
import org.springframework.data.cassandra.repository.Query;

import com.ecommerce.order.persistence.OrderByCustomer;
import com.ecommerce.order.persistence.OrderByCustomerKey;

public interface OrderByCustomerRepository
		extends CassandraRepository<OrderByCustomer, OrderByCustomerKey> {

	@Query("SELECT * FROM orders_by_customer WHERE customer_id = ?0 LIMIT 50")
	List<OrderByCustomer> findLatest50ByCustomerId(UUID customerId);
}
