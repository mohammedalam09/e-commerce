package com.ecommerce.inventory.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.ecommerce.inventory.entity.InventoryReservation;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<InventoryReservation> findByOrderId(UUID orderId);
}
