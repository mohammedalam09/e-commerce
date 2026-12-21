package com.ecommerce.order.repository;

import java.util.UUID;

import org.springframework.data.cassandra.repository.CassandraRepository;

import com.ecommerce.order.persistence.OrderById;

public interface OrderByIdRepository extends CassandraRepository<OrderById, UUID> {
}
