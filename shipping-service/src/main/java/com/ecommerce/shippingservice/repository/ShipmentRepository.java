package com.ecommerce.shippingservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ecommerce.shippingservice.entity.Shipment;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {
	List<Shipment> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
	Optional<Shipment> findByIdAndCustomerId(UUID id, UUID customerId);
	boolean existsByOrderId(UUID orderId);
	Optional<Shipment> findByOrderId(UUID orderId);
}
