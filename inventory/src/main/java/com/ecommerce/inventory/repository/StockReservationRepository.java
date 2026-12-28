package com.ecommerce.inventory.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.inventory.entity.StockReservation;

import jakarta.persistence.LockModeType;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select reservation from StockReservation reservation
			where reservation.orderId = :orderId
			order by reservation.productId, reservation.sellerId, reservation.warehouseId
			""")
	List<StockReservation> findAllForUpdateByOrderId(@Param("orderId") Long orderId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select reservation from StockReservation reservation
			where reservation.orderReference = :orderId
			order by reservation.productId, reservation.sellerId, reservation.warehouseId
			""")
	List<StockReservation> findAllForUpdateByOrderReference(@Param("orderId") UUID orderId);
}
