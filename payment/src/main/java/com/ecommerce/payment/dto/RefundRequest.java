package com.ecommerce.payment.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

public record RefundRequest(
        @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        String reason) {
}
