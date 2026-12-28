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
@Table(name = "stock_reservations")
@Data
public class StockReservation {
@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reservationId;

    private Long orderId;

    private UUID orderReference;

    private Long orderItemId;

    private String productId;

    private Long sellerId;

    private Long warehouseId;

    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private ReservationStatus reservationStatus;

    private LocalDateTime expiresAt;

    private LocalDateTime createdAt;
}
