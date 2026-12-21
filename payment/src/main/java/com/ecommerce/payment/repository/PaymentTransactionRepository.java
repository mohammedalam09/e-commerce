package com.ecommerce.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.payment.entity.PaymentTransaction;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    List<PaymentTransaction> findAllByPaymentIdOrderByTransactionDateAsc(Long paymentId);

    Optional<PaymentTransaction> findByGatewayTransactionId(String gatewayTransactionId);
}
