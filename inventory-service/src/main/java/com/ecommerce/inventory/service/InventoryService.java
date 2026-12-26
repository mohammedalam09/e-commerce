package com.ecommerce.inventory.service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.inventory.dto.InventoryProductRequest;
import com.ecommerce.inventory.dto.InventoryProductResponse;
import com.ecommerce.inventory.dto.InventoryProductUpdateRequest;
import com.ecommerce.inventory.dto.ReservationItemRequest;
import com.ecommerce.inventory.dto.ReservationRequest;
import com.ecommerce.inventory.dto.ReservationResponse;
import com.ecommerce.inventory.dto.StockAdjustmentRequest;
import com.ecommerce.inventory.entity.InsufficientInventoryException;
import com.ecommerce.inventory.entity.InventoryAdjustment;
import com.ecommerce.inventory.entity.InventoryProduct;
import com.ecommerce.inventory.entity.InventoryReservation;
import com.ecommerce.inventory.entity.InventoryReservationItem;
import com.ecommerce.inventory.entity.ReservationStatus;
import com.ecommerce.inventory.exception.InventoryConflictException;
import com.ecommerce.inventory.exception.InventoryProductNotFoundException;
import com.ecommerce.inventory.repository.InventoryProductRepository;
import com.ecommerce.inventory.repository.InventoryAdjustmentRepository;
import com.ecommerce.inventory.repository.InventoryReservationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InventoryService {

	private final InventoryProductRepository productRepository;
	private final InventoryAdjustmentRepository adjustmentRepository;
	private final InventoryReservationRepository reservationRepository;

	@Transactional
	public InventoryProductResponse createProduct(InventoryProductRequest request) {
		if (productRepository.existsBySku(request.sku().trim())) {
			throw new InventoryConflictException("A product with this SKU already exists");
		}
		return InventoryProductResponse.from(
				productRepository.save(new InventoryProduct(request)));
	}

	@Transactional(readOnly = true)
	public List<InventoryProductResponse> getProducts() {
		return productRepository.findAllByOrderByNameAsc().stream()
				.map(InventoryProductResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public InventoryProductResponse getProduct(UUID productId) {
		return productRepository.findById(productId)
				.map(InventoryProductResponse::from)
				.orElseThrow(InventoryProductNotFoundException::new);
	}

	@Transactional
	public InventoryProductResponse updateProduct(
			UUID productId, InventoryProductUpdateRequest request) {
		InventoryProduct product = productRepository.findByIdForUpdate(productId)
				.orElseThrow(InventoryProductNotFoundException::new);
		productRepository.findBySku(request.sku().trim())
				.filter(existing -> !existing.getId().equals(productId))
				.ifPresent(existing -> {
					throw new InventoryConflictException("A product with this SKU already exists");
				});
		product.updateDetails(request);
		return InventoryProductResponse.from(product);
	}

	@Transactional
	public InventoryProductResponse adjustStock(UUID productId, StockAdjustmentRequest request) {
		if (request.quantityDelta() == 0) {
			throw new IllegalArgumentException("Quantity delta cannot be zero");
		}
		InventoryProduct product = productRepository.findByIdForUpdate(productId)
				.orElseThrow(InventoryProductNotFoundException::new);
		product.adjustAvailableQuantity(request.quantityDelta());
		adjustmentRepository.save(new InventoryAdjustment(
				product, request.quantityDelta(), request.reason()));
		return InventoryProductResponse.from(product);
	}

	@Transactional
	public void deleteProduct(UUID productId) {
		InventoryProduct product = productRepository.findByIdForUpdate(productId)
				.orElseThrow(InventoryProductNotFoundException::new);
		if (product.getReservedQuantity() > 0) {
			throw new InventoryConflictException("Product with reserved stock cannot be deactivated");
		}
		product.deactivate();
	}

	@Transactional
	public ReservationResponse reserve(ReservationRequest request) {
		Map<UUID, Integer> quantities = normalizeItems(request.items());
		InventoryReservation existing = reservationRepository.findByOrderId(request.orderId())
				.orElse(null);
		if (existing != null) {
			if (!existing.hasSameItems(quantities)) {
				throw new InventoryConflictException("Order already has a different reservation");
			}
			if (existing.getStatus() != ReservationStatus.RESERVED) {
				throw new InventoryConflictException("Order reservation is no longer active");
			}
			return ReservationResponse.from(existing);
		}

		Map<UUID, InventoryProduct> products = lockProducts(quantities);
		quantities.forEach((productId, quantity) -> products.get(productId).reserve(quantity));

		InventoryReservation reservation = new InventoryReservation(request.orderId());
		quantities.forEach((productId, quantity) ->
				reservation.addItem(products.get(productId), quantity));
		return ReservationResponse.from(reservationRepository.save(reservation));
	}

	@Transactional
	public ReservationResponse release(UUID orderId) {
		InventoryReservation reservation = reservationRepository.findByOrderId(orderId)
				.orElse(null);
		if (reservation == null) {
			// Keep a tombstone so a delayed duplicate RESERVE command cannot recreate stock
			// after compensation was already acknowledged.
			InventoryReservation released = new InventoryReservation(orderId);
			released.release();
			return ReservationResponse.from(reservationRepository.save(released));
		}
		if (reservation.getStatus() == ReservationStatus.RELEASED) {
			return ReservationResponse.from(reservation);
		}
		if (reservation.getStatus() != ReservationStatus.RESERVED) {
			throw new InventoryConflictException("Fulfilled reservation cannot be released");
		}
		Map<UUID, Integer> quantities = reservationQuantities(reservation);
		Map<UUID, InventoryProduct> products = lockProducts(quantities);
		quantities.forEach((productId, quantity) -> products.get(productId).release(quantity));
		reservation.release();
		return ReservationResponse.from(reservation);
	}

	@Transactional
	public ReservationResponse fulfill(UUID orderId) {
		InventoryReservation reservation = getReservation(orderId);
		if (reservation.getStatus() == ReservationStatus.FULFILLED) {
			return ReservationResponse.from(reservation);
		}
		if (reservation.getStatus() != ReservationStatus.RESERVED) {
			throw new InventoryConflictException("Released reservation cannot be fulfilled");
		}
		Map<UUID, Integer> quantities = reservationQuantities(reservation);
		Map<UUID, InventoryProduct> products = lockProducts(quantities);
		quantities.forEach((productId, quantity) -> products.get(productId).fulfill(quantity));
		reservation.fulfill();
		return ReservationResponse.from(reservation);
	}

	@Transactional
	public ReservationResponse restock(UUID orderId) {
		InventoryReservation reservation = getReservation(orderId);
		if (reservation.getStatus() == ReservationStatus.RESTOCKED) {
			return ReservationResponse.from(reservation);
		}
		if (reservation.getStatus() != ReservationStatus.FULFILLED) {
			throw new InventoryConflictException("Only fulfilled inventory can be restocked");
		}
		Map<UUID, Integer> quantities = reservationQuantities(reservation);
		Map<UUID, InventoryProduct> products = lockProducts(quantities);
		quantities.forEach((productId, quantity) -> products.get(productId).adjustAvailableQuantity(quantity));
		reservation.restock();
		return ReservationResponse.from(reservation);
	}

	@Transactional
	public ReservationResponse compensate(UUID orderId) {
		InventoryReservation reservation = reservationRepository.findByOrderId(orderId).orElse(null);
		if (reservation == null || reservation.getStatus() == ReservationStatus.RELEASED) {
			return release(orderId);
		}
		if (reservation.getStatus() == ReservationStatus.RESTOCKED) {
			return ReservationResponse.from(reservation);
		}
		if (reservation.getStatus() == ReservationStatus.RESERVED) {
			return release(orderId);
		}
		return restock(orderId);
	}

	private InventoryReservation getReservation(UUID orderId) {
		return reservationRepository.findByOrderId(orderId)
				.orElseThrow(() -> new InventoryConflictException("Order reservation not found"));
	}

	private Map<UUID, InventoryProduct> lockProducts(Map<UUID, Integer> quantities) {
		Map<UUID, InventoryProduct> products = new TreeMap<>();
		for (UUID productId : quantities.keySet()) {
			InventoryProduct product = productRepository.findByIdForUpdate(productId)
					.orElseThrow(InventoryProductNotFoundException::new);
			products.put(productId, product);
		}
		return products;
	}

	private Map<UUID, Integer> normalizeItems(List<ReservationItemRequest> items) {
		Map<UUID, Integer> quantities = new TreeMap<>();
		for (ReservationItemRequest item : items) {
			try {
				quantities.merge(item.productId(), item.quantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new IllegalArgumentException("Requested quantity exceeds supported range", exception);
			}
		}
		return quantities;
	}

	private Map<UUID, Integer> reservationQuantities(InventoryReservation reservation) {
		Map<UUID, Integer> quantities = new TreeMap<>();
		for (InventoryReservationItem item : reservation.getItems()) {
			quantities.put(item.getProductId(), item.getQuantity());
		}
		return quantities;
	}
}
