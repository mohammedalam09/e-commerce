package com.ecommerce.inventory.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "inventory_transactions")
@Data
public class InventoryTransaction {
   @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    private String productId;

    private Long sellerId;

    private Long warehouseId;

    private Long orderId;

    private UUID orderReference;

    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private InventoryTransactionType transactionType;

    private String remarks;

    private LocalDateTime createdAt;

}
