package com.ecommerce.inventory.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.inventory.entity.InventoryProduct;

import jakarta.persistence.LockModeType;

public interface InventoryProductRepository extends JpaRepository<InventoryProduct, UUID> {

	List<InventoryProduct> findAllByOrderByNameAsc();

	boolean existsBySku(String sku);

	Optional<InventoryProduct> findBySku(String sku);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select product from InventoryProduct product where product.id = :id")
	Optional<InventoryProduct> findByIdForUpdate(@Param("id") UUID id);
}
