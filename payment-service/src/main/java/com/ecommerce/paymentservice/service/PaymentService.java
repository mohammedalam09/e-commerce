package com.ecommerce.paymentservice.service;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.ecommerce.paymentservice.api.AuthorizePaymentRequest;
import com.ecommerce.paymentservice.api.InitiatePaymentRequest;
import com.ecommerce.paymentservice.api.PaymentResponse;
import com.ecommerce.paymentservice.entity.Payment;
import com.ecommerce.paymentservice.entity.PaymentStatus;
import com.ecommerce.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {
	private final PaymentRepository repository;
	@Value("${app.payment.simulated-decline-method:}")
	private String simulatedDeclineMethod;

	@Transactional
	public PaymentResponse authorize(UUID orderId, AuthorizePaymentRequest request) {
		Payment payment = repository.findBySagaOrderId(orderId)
				.or(() -> repository.findFirstByOrderIdOrderByCreatedAtAsc(orderId)).orElse(null);
		if (payment == null) {
			payment = repository.save(new Payment(orderId, request.customerId(), request.amount(),
					request.paymentMethod(), request.currency(), "saga:" + orderId));
		} else if (!payment.getCustomerId().equals(request.customerId())
				|| payment.getAmount().compareTo(request.amount()) != 0
				|| payment.getPaymentMethod() != request.paymentMethod()
				|| !payment.getCurrency().equals(request.currency())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment details do not match this order");
		}
		payment.bindToSaga(orderId);
		payment.authorize(request.paymentMethod().name().equals(simulatedDeclineMethod));
		return PaymentResponse.from(payment);
	}

	@Transactional
	public PaymentResponse capture(UUID orderId) {
		Payment payment = getOrderPayment(orderId);
		payment.capture();
		return PaymentResponse.from(payment);
	}

	@Transactional
	public PaymentResponse compensate(UUID orderId) {
		Payment payment = repository.findBySagaOrderId(orderId)
				.or(() -> repository.findFirstByOrderIdOrderByCreatedAtAsc(orderId)).orElse(null);
		if (payment == null) return null;
		payment.compensate();
		return PaymentResponse.from(payment);
	}

	private Payment getOrderPayment(UUID orderId) {
		return repository.findBySagaOrderId(orderId)
				.or(() -> repository.findFirstByOrderIdOrderByCreatedAtAsc(orderId))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
	}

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
