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
@Table(name = "payment_transactions")
@Data
public class PaymentTransaction {
 @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long transactionId;

    private Long paymentId;

    private String gatewayTransactionId;

    private BigDecimal transactionAmount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus transactionStatus;

    private String responseMessage;

    private LocalDateTime transactionDate;
}
