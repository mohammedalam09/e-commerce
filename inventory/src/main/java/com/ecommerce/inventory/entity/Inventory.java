package com.ecommerce.inventory.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Data;

@Entity
@Table(
    name = "inventory",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"product_id", "seller_id", "warehouse_id"}
    )
)
@Data
public class Inventory {
 @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long inventoryId;

    private String productId;

    private Long sellerId;

    private Long warehouseId;

    private Integer availableQuantity;

    private Integer reservedQuantity;

    @Version
    private Long version;

    private LocalDateTime updatedAt;
}
