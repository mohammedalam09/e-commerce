package com.ecommerce.inventory.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.inventory.entity.Inventory;

import jakarta.persistence.LockModeType;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select inventory from Inventory inventory
			where inventory.productId = :productId
				and inventory.sellerId = :sellerId
				and inventory.warehouseId = :warehouseId
			""")
	Optional<Inventory> findForUpdate(
			@Param("productId") String productId,
			@Param("sellerId") Long sellerId,
			@Param("warehouseId") Long warehouseId);

	@Query("""
			select coalesce(sum(inventory.availableQuantity), 0)
			from Inventory inventory
			where inventory.productId = :productId
			""")
	Long sumAvailableQuantityByProductId(@Param("productId") String productId);
}
