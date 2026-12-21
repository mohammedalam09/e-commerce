package com.ecommerce.payment.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
@Entity
@Table(name = "refunds")
@Data
public class Refund {
   @Id
   @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long refundId;

    private Long paymentId;

    private Long orderId;

    private BigDecimal refundAmount;

    private String refundReason;

    @Enumerated(EnumType.STRING)
    private RefundStatus refundStatus;

    private String gatewayRefundReference;

    private LocalDateTime createdAt;

}
