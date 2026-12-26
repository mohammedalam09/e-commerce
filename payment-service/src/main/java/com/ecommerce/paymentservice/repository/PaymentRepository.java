package com.ecommerce.paymentservice.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ecommerce.paymentservice.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
	List<Payment> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);
	Optional<Payment> findByCustomerIdAndIdempotencyKey(UUID customerId, String idempotencyKey);
	Optional<Payment> findByIdAndCustomerId(UUID id, UUID customerId);
	Optional<Payment> findByOrderId(UUID orderId);
	Optional<Payment> findFirstByOrderIdOrderByCreatedAtAsc(UUID orderId);
	Optional<Payment> findBySagaOrderId(UUID sagaOrderId);
}
