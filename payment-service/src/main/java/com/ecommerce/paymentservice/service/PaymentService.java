package com.ecommerce.paymentservice.service;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.ecommerce.paymentservice.api.InitiatePaymentRequest;
import com.ecommerce.paymentservice.api.PaymentResponse;
import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {
	private final PaymentRepository repository;

	@Transactional
	public PaymentResponse initiate(UUID customerId, String idempotencyKey, InitiatePaymentRequest request) {
		if (idempotencyKey != null && !idempotencyKey.isBlank()) {
			Payment existing = repository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey).orElse(null);
			if (existing != null) {
				if (!existing.getOrderId().equals(request.orderId())
						|| existing.getAmount().compareTo(request.amount()) != 0
						|| existing.getPaymentMethod() != request.paymentMethod()) {
					throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key already used");
				}
				return PaymentResponse.from(existing);
			}
		}
		return PaymentResponse.from(repository.save(new Payment(request.orderId(), customerId,
				request.amount(), request.paymentMethod(), idempotencyKey)));
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> getAll(UUID customerId) {
		return repository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
				.map(PaymentResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public PaymentResponse get(UUID customerId, UUID paymentId) {
		return repository.findByIdAndCustomerId(paymentId, customerId).map(PaymentResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
	}
}
