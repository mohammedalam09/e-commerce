package com.ecommerce.payment.exception;

import java.util.UUID;

public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(Long paymentId) {
        super("Payment " + paymentId + " was not found");
    }

    public PaymentNotFoundException(UUID orderReference) {
        super("Payment for order " + orderReference + " was not found");
    }
}
