package com.ecommerce.paymentservice.api;

import java.math.BigDecimal;
import java.util.UUID;
import com.ecommerce.paymentservice.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record InitiatePaymentRequest(
		@NotNull UUID orderId,
		@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
		@NotNull PaymentMethod paymentMethod) {}
