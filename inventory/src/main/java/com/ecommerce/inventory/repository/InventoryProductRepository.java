package com.ecommerce.inventory.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.inventory.entity.InventoryProduct;

public interface InventoryProductRepository extends JpaRepository<InventoryProduct, UUID> {

	Optional<InventoryProduct> findByProductId(String productId);

	@Query("""
			select coalesce(sum(inventory.availableQuantity), 0)
			from Inventory inventory
			where inventory.productId = :productId
			""")
	Long sumAvailableQuantityByProductId(@Param("productId") String productId);
}
