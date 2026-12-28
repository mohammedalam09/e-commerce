package com.ecommerce.payment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.ecommerce.payment.entity.PaymentMethod;
import com.ecommerce.payment.entity.PaymentStatus;
import com.ecommerce.payment.entity.PaymentTransaction;
import com.ecommerce.payment.entity.Refund;

public record PaymentResponse(
        Long paymentId,
        Long orderId,
        Long customerId,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String gatewayReference,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<TransactionResponse> transactions,
        List<RefundResponse> refunds,
        UUID orderReference,
        UUID customerReference,
        String currency) {

    public static PaymentResponse from(
            com.ecommerce.payment.entity.Payment payment,
            List<PaymentTransaction> transactions,
            List<Refund> refunds) {
        return new PaymentResponse(
                payment.getPaymentId(),
                payment.getOrderId(),
                payment.getCustomerId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getGatewayReference(),
                payment.getCreatedAt(),
                payment.getUpdatedAt(),
                transactions.stream().map(TransactionResponse::from).toList(),
                refunds.stream().map(RefundResponse::from).toList(),
                payment.getOrderReference(),
                payment.getCustomerReference(),
                payment.getCurrency());
    }

    public record TransactionResponse(
            Long transactionId,
            String gatewayTransactionId,
            BigDecimal amount,
            PaymentStatus status,
            String responseMessage,
            LocalDateTime transactionDate) {

        private static TransactionResponse from(PaymentTransaction transaction) {
            return new TransactionResponse(
                    transaction.getTransactionId(),
                    transaction.getGatewayTransactionId(),
                    transaction.getTransactionAmount(),
                    transaction.getTransactionStatus(),
                    transaction.getResponseMessage(),
                    transaction.getTransactionDate());
        }
    }

    public record RefundResponse(
            Long refundId,
            BigDecimal amount,
            String reason,
            com.ecommerce.payment.entity.RefundStatus status,
            String gatewayRefundReference,
            LocalDateTime createdAt) {

        private static RefundResponse from(Refund refund) {
            return new RefundResponse(
                    refund.getRefundId(),
                    refund.getRefundAmount(),
                    refund.getRefundReason(),
                    refund.getRefundStatus(),
                    refund.getGatewayRefundReference(),
                    refund.getCreatedAt());
        }
    }
}
