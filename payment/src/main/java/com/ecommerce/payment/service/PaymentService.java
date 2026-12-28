package com.ecommerce.payment.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.payment.dto.InitiatePaymentRequest;
import com.ecommerce.payment.dto.PaymentCommand;
import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.dto.NotificationEvent;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.dto.PaymentWebhookRequest;
import com.ecommerce.payment.dto.RefundRequest;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.entity.PaymentMethod;
import com.ecommerce.payment.entity.PaymentStatus;
import com.ecommerce.payment.entity.PaymentTransaction;
import com.ecommerce.payment.entity.Refund;
import com.ecommerce.payment.entity.RefundStatus;
import com.ecommerce.payment.exception.PaymentConflictException;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.kafka.PaymentProducer;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.repository.PaymentTransactionRepository;
import com.ecommerce.payment.repository.RefundRepository;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final RefundRepository refundRepository;
    private final PaymentProducer paymentProducer;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentTransactionRepository transactionRepository,
            RefundRepository refundRepository,
            PaymentProducer paymentProducer) {
        this.paymentRepository = paymentRepository;
        this.transactionRepository = transactionRepository;
        this.refundRepository = refundRepository;
        this.paymentProducer = paymentProducer;
    }

    @Transactional
    public PaymentResponse initiatePayment(InitiatePaymentRequest request) {
        var existingPayment = paymentRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existingPayment.isPresent()) {
            Payment payment = existingPayment.get();
            if (!payment.getOrderId().equals(request.orderId())
                    || !payment.getCustomerId().equals(request.customerId())
                    || payment.getAmount().compareTo(request.amount()) != 0
                    || payment.getPaymentMethod() != request.paymentMethod()) {
                throw new PaymentConflictException("Idempotency key was already used for a different payment");
            }
            return getPaymentResponse(payment);
        }

        LocalDateTime now = LocalDateTime.now();
        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setCustomerId(request.customerId());
        payment.setCurrency("USD");
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setIdempotencyKey(request.idempotencyKey());
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        payment = paymentRepository.save(payment);

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setPaymentId(payment.getPaymentId());
        transaction.setTransactionAmount(payment.getAmount());
        transaction.setTransactionStatus(PaymentStatus.PENDING);
        transaction.setResponseMessage("Payment initiated; awaiting gateway confirmation");
        transaction.setTransactionDate(now);
        transactionRepository.save(transaction);

        paymentProducer.publish(new PaymentEvent(
                "PAYMENT_INITIATED",
                payment.getPaymentId(),
                payment.getOrderId(),
                null,
                payment.getAmount(),
                payment.getPaymentStatus().name(),
                now));
        return getPaymentResponse(payment);
    }

    @Transactional
    public PaymentResponse initiatePayment(PaymentCommand request) {
        if (request.orderId() == null || request.customerId() == null || request.amount() == null
                || request.amount().signum() <= 0 || request.idempotencyKey() == null
                || request.idempotencyKey().isBlank()) {
            throw new IllegalArgumentException("Payment command is missing a required field");
        }
        PaymentMethod paymentMethod;
        try {
            paymentMethod = PaymentMethod.valueOf(request.paymentMethod());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Unsupported payment method", exception);
        }

        var existingPayment = paymentRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existingPayment.isPresent()) {
            Payment payment = existingPayment.get();
            if (!request.orderId().equals(payment.getOrderReference())
                    || !request.customerId().equals(payment.getCustomerReference())
                    || payment.getAmount().compareTo(request.amount()) != 0
                    || payment.getPaymentMethod() != paymentMethod) {
                throw new PaymentConflictException("Idempotency key was already used for a different payment");
            }
            return getPaymentResponse(payment);
        }

        LocalDateTime now = LocalDateTime.now();
        Payment payment = new Payment();
        payment.setOrderReference(request.orderId());
        payment.setCustomerReference(request.customerId());
        payment.setCustomerEmail(request.customerEmail());
        payment.setCustomerPhone(request.customerPhone());
        payment.setCurrency(request.currency());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(paymentMethod);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setIdempotencyKey(request.idempotencyKey());
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        payment = paymentRepository.save(payment);

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setPaymentId(payment.getPaymentId());
        transaction.setTransactionAmount(payment.getAmount());
        transaction.setTransactionStatus(PaymentStatus.PENDING);
        transaction.setResponseMessage("Payment initiated; awaiting gateway confirmation");
        transaction.setTransactionDate(now);
        transactionRepository.save(transaction);

        paymentProducer.publish(new PaymentEvent(
                "PAYMENT_INITIATED",
                payment.getPaymentId(),
                null,
                null,
                payment.getAmount(),
                payment.getPaymentStatus().name(),
                now,
                payment.getOrderReference(),
                payment.getCustomerReference(),
                payment.getCustomerEmail(),
                payment.getCustomerPhone(),
                payment.getCurrency()));
        return getPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
        return getPaymentResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderReference(UUID orderReference) {
        Payment payment = paymentRepository.findFirstByOrderReference(orderReference)
                .orElseThrow(() -> new PaymentNotFoundException(orderReference));
        return getPaymentResponse(payment);
    }

    @Transactional
    public PaymentResponse refundPayment(Long paymentId, RefundRequest request) {
        Payment payment = getPaymentForUpdate(paymentId);
        if (payment.getPaymentStatus() != PaymentStatus.SUCCESS
                && payment.getPaymentStatus() != PaymentStatus.REFUNDED) {
            throw new PaymentConflictException("Only successful payments can be refunded");
        }

        List<Refund> refunds = refundRepository.findAllByPaymentIdOrderByCreatedAtAsc(paymentId);
        BigDecimal alreadyRefunded = refunds.stream()
                .filter(refund -> refund.getRefundStatus() != RefundStatus.FAILED)
                .map(Refund::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal amount = request.amount() == null
                ? payment.getAmount().subtract(alreadyRefunded)
                : request.amount();
        BigDecimal remaining = payment.getAmount().subtract(alreadyRefunded);
        if (amount.signum() <= 0 || amount.compareTo(remaining) > 0) {
            throw new PaymentConflictException("Refund amount must be greater than zero and no more than "
                    + remaining.toPlainString());
        }

        LocalDateTime now = LocalDateTime.now();
        Refund refund = new Refund();
        refund.setPaymentId(paymentId);
        refund.setOrderId(payment.getOrderId());
        refund.setRefundAmount(amount);
        refund.setRefundReason(request.reason());
        refund.setRefundStatus(RefundStatus.PROCESSING);
        refund.setCreatedAt(now);
        refund = refundRepository.save(refund);

        paymentProducer.publish(new PaymentEvent(
                "REFUND_REQUESTED",
                paymentId,
                payment.getOrderId(),
                refund.getRefundId(),
                amount,
                refund.getRefundStatus().name(),
                now));
        return getPaymentResponse(payment);
    }

    @Transactional
    public void processGatewayCallback(PaymentWebhookRequest callback) {
        String eventType = callback.eventType() == null ? "PAYMENT" : callback.eventType();
        if ("REFUND".equalsIgnoreCase(eventType)) {
            processRefundCallback(callback);
            return;
        }
        if (!"PAYMENT".equalsIgnoreCase(eventType)) {
            throw new IllegalArgumentException("Gateway callback eventType must be PAYMENT or REFUND");
        }

        Payment payment = getPaymentForUpdate(callback.paymentId());
        if (callback.gatewayTransactionId() == null || callback.gatewayTransactionId().isBlank()
                || callback.gatewayReference() == null || callback.gatewayReference().isBlank()) {
            throw new IllegalArgumentException("Payment callback requires gatewayReference and gatewayTransactionId");
        }
        if (callback.status() != PaymentStatus.SUCCESS && callback.status() != PaymentStatus.FAILED) {
            throw new IllegalArgumentException("Gateway callback status must be SUCCESS or FAILED");
        }

        var existingTransaction = transactionRepository
                .findByGatewayTransactionId(callback.gatewayTransactionId());
        if (existingTransaction.isPresent()) {
            PaymentTransaction transaction = existingTransaction.get();
            if (transaction.getPaymentId().equals(callback.paymentId())
                    && transaction.getTransactionStatus() == callback.status()) {
                return;
            }
            throw new PaymentConflictException("Gateway transaction ID has already been processed");
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING
                && payment.getPaymentStatus() != PaymentStatus.INITIATED) {
            throw new PaymentConflictException("Payment already has a terminal status");
        }

        LocalDateTime now = LocalDateTime.now();
        payment.setPaymentStatus(callback.status());
        payment.setGatewayReference(callback.gatewayReference());
        payment.setUpdatedAt(now);
        paymentRepository.save(payment);

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setPaymentId(payment.getPaymentId());
        transaction.setGatewayTransactionId(callback.gatewayTransactionId());
        transaction.setTransactionAmount(payment.getAmount());
        transaction.setTransactionStatus(callback.status());
        transaction.setResponseMessage(callback.message());
        transaction.setTransactionDate(now);
        transactionRepository.save(transaction);

        if (payment.getOrderReference() != null && payment.getCustomerReference() != null) {
            String status = callback.status().name();
            String paymentEventType = callback.status() == PaymentStatus.SUCCESS
                    ? "PAYMENT_SUCCEEDED"
                    : "PAYMENT_FAILED";
            paymentProducer.publish(new PaymentEvent(
                    paymentEventType,
                    payment.getPaymentId(),
                    payment.getOrderId(),
                    null,
                    payment.getAmount(),
                    status,
                    now,
                    payment.getOrderReference(),
                    payment.getCustomerReference(),
                    payment.getCustomerEmail(),
                    payment.getCustomerPhone(),
                    payment.getCurrency()));
            paymentProducer.publishNotification(new NotificationEvent(
                    payment.getPaymentId() + ":" + status,
                    paymentEventType,
                    payment.getOrderReference(),
                    payment.getCustomerReference(),
                    payment.getCustomerEmail(),
                    payment.getCustomerPhone(),
                    eventType.replace('_', ' '),
                    "Payment for order " + payment.getOrderReference() + " " + status.toLowerCase() + ".",
                    now.toInstant(java.time.ZoneOffset.UTC)));
        }
    }

    private void processRefundCallback(PaymentWebhookRequest callback) {
        if (callback.refundId() == null || callback.refundStatus() == null) {
            throw new IllegalArgumentException("Refund callback requires refundId and refundStatus");
        }
        if (callback.refundStatus() != RefundStatus.COMPLETED
                && callback.refundStatus() != RefundStatus.FAILED) {
            throw new IllegalArgumentException("Refund callback status must be COMPLETED or FAILED");
        }

        Payment payment = getPaymentForUpdate(callback.paymentId());
        Refund refund = refundRepository.findForUpdateByRefundIdAndPaymentId(
                        callback.refundId(), callback.paymentId())
                .orElseThrow(() -> new PaymentConflictException("Refund does not belong to this payment"));
        if (refund.getRefundStatus() == callback.refundStatus()) {
            return;
        }
        if (refund.getRefundStatus() != RefundStatus.PROCESSING) {
            throw new PaymentConflictException("Refund already has a terminal status");
        }

        refund.setRefundStatus(callback.refundStatus());
        refund.setGatewayRefundReference(callback.gatewayRefundReference());
        refundRepository.save(refund);

        if (callback.refundStatus() == RefundStatus.COMPLETED) {
            List<Refund> refunds = refundRepository.findAllByPaymentIdOrderByCreatedAtAsc(payment.getPaymentId());
            BigDecimal completedAmount = refunds.stream()
                    .filter(item -> item.getRefundStatus() == RefundStatus.COMPLETED)
                    .map(Refund::getRefundAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (completedAmount.compareTo(payment.getAmount()) == 0) {
                payment.setPaymentStatus(PaymentStatus.REFUNDED);
                payment.setUpdatedAt(LocalDateTime.now());
                paymentRepository.save(payment);
            }
        }
    }

    private Payment getPaymentForUpdate(Long paymentId) {
        return paymentRepository.findForUpdateById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }

    private PaymentResponse getPaymentResponse(Payment payment) {
        List<PaymentTransaction> transactions = transactionRepository
                .findAllByPaymentIdOrderByTransactionDateAsc(payment.getPaymentId());
        List<Refund> refunds = refundRepository.findAllByPaymentIdOrderByCreatedAtAsc(payment.getPaymentId());
        return PaymentResponse.from(payment, transactions, refunds);
    }
}
