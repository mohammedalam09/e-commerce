package com.ecommerce.payment.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecommerce.payment.dto.RefundRequest;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.entity.PaymentMethod;
import com.ecommerce.payment.entity.PaymentStatus;
import com.ecommerce.payment.entity.Refund;
import com.ecommerce.payment.entity.RefundStatus;
import com.ecommerce.payment.exception.PaymentConflictException;
import com.ecommerce.payment.kafka.PaymentProducer;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.repository.PaymentTransactionRepository;
import com.ecommerce.payment.repository.RefundRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentTransactionRepository transactionRepository;

    @Mock
    private RefundRepository refundRepository;

    @Mock
    private PaymentProducer paymentProducer;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void rejectsRefundsExceedingTheRemainingBalance() {
        Payment payment = new Payment();
        payment.setPaymentId(12L);
        payment.setOrderId(34L);
        payment.setAmount(new BigDecimal("100.00"));
        payment.setPaymentStatus(PaymentStatus.SUCCESS);

        Refund pendingRefund = new Refund();
        pendingRefund.setRefundAmount(new BigDecimal("80.00"));
        pendingRefund.setRefundStatus(RefundStatus.PROCESSING);

        when(paymentRepository.findForUpdateById(12L)).thenReturn(Optional.of(payment));
        when(refundRepository.findAllByPaymentIdOrderByCreatedAtAsc(12L)).thenReturn(List.of(pendingRefund));

        assertThrows(PaymentConflictException.class, () -> paymentService.refundPayment(
                12L, new RefundRequest(new BigDecimal("30.00"), "duplicate request")));

        verify(refundRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(paymentProducer, never()).publish(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void retriesAnIdenticalInitiationWithoutCreatingAnotherPayment() {
        Payment payment = new Payment();
        payment.setPaymentId(12L);
        payment.setOrderId(34L);
        payment.setCustomerId(56L);
        payment.setAmount(new BigDecimal("25.00"));
        payment.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(LocalDateTime.now());
        payment.setUpdatedAt(payment.getCreatedAt());

        when(paymentRepository.findByIdempotencyKey("request-123")).thenReturn(Optional.of(payment));
        when(transactionRepository.findAllByPaymentIdOrderByTransactionDateAsc(12L)).thenReturn(List.of());
        when(refundRepository.findAllByPaymentIdOrderByCreatedAtAsc(12L)).thenReturn(List.of());

        paymentService.initiatePayment(new com.ecommerce.payment.dto.InitiatePaymentRequest(
                34L,
                56L,
                new BigDecimal("25.00"),
                PaymentMethod.CREDIT_CARD,
                "request-123"));

        verify(paymentRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(paymentProducer, never()).publish(org.mockito.ArgumentMatchers.any());
    }
}
