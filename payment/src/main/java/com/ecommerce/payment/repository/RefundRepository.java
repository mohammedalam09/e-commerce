package com.ecommerce.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ecommerce.payment.entity.Refund;

import jakarta.persistence.LockModeType;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findAllByPaymentIdOrderByCreatedAtAsc(Long paymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select refund from Refund refund where refund.refundId = :refundId "
            + "and refund.paymentId = :paymentId")
    Optional<Refund> findForUpdateByRefundIdAndPaymentId(
            @Param("refundId") Long refundId,
            @Param("paymentId") Long paymentId);
}
