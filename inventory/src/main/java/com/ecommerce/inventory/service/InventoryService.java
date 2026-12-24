package com.ecommerce.inventory.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.inventory.dto.InventoryRequest;
import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.dto.StockReservationRequest;
import com.ecommerce.inventory.dto.StockReservationResponse;
import com.ecommerce.inventory.entity.Inventory;
import com.ecommerce.inventory.entity.InventoryTransaction;
import com.ecommerce.inventory.entity.InventoryTransactionType;
import com.ecommerce.inventory.entity.ReservationStatus;
import com.ecommerce.inventory.entity.StockReservation;
import com.ecommerce.inventory.exception.InsufficientStockException;
import com.ecommerce.inventory.exception.InvalidReservationStateException;
import com.ecommerce.inventory.exception.InventoryNotFoundException;
import com.ecommerce.inventory.exception.ReservationNotFoundException;
import com.ecommerce.inventory.repository.InventoryRepository;
import com.ecommerce.inventory.repository.InventoryTransactionRepository;
import com.ecommerce.inventory.repository.StockReservationRepository;

@Service
public class InventoryService {

	private final InventoryRepository inventoryRepository;
	private final InventoryTransactionRepository transactionRepository;
	private final StockReservationRepository reservationRepository;

	public InventoryService(
			InventoryRepository inventoryRepository,
			InventoryTransactionRepository transactionRepository,
			StockReservationRepository reservationRepository) {
		this.inventoryRepository = inventoryRepository;
		this.transactionRepository = transactionRepository;
		this.reservationRepository = reservationRepository;
	}

	@Transactional
	public Inventory addStock(InventoryRequest request) {
		if (request.quantity() <= 0) {
			throw new IllegalArgumentException("quantity must be greater than zero when adding stock");
		}

		Inventory inventory = inventoryRepository.findForUpdate(
				request.productId(), request.sellerId(), request.warehouseId())
				.orElseGet(() -> newInventory(request));
		inventory.setAvailableQuantity(addQuantity(inventory.getAvailableQuantity(), request.quantity()));//current+additional
		inventory.setUpdatedAt(LocalDateTime.now());
		inventoryRepository.save(inventory);
		recordTransaction(inventory, null, request.quantity(), InventoryTransactionType.STOCK_ADDED, "Stock added");
		return inventory;
	}

	@Transactional(readOnly = true)
	public StockResponse getTotalAvailableStock(String productId) {
		Long totalAvailableQuantity =
				inventoryRepository.sumAvailableQuantityByProductId(productId);
		return new StockResponse(productId, totalAvailableQuantity);
	}

	@Transactional
	public InventoryResponse updateStock(InventoryRequest request) {
		Inventory inventory = getInventoryForUpdate(
				request.productId(), request.sellerId(), request.warehouseId());
		int difference = Math.abs(request.quantity() - inventory.getAvailableQuantity());
		inventory.setAvailableQuantity(request.quantity());
		inventory.setUpdatedAt(LocalDateTime.now());
		inventoryRepository.save(inventory);
		recordTransaction(
				inventory,
				null,
				difference,
				InventoryTransactionType.STOCK_ADJUSTED,
				"Available stock set to " + request.quantity());
		return InventoryResponse.from(inventory);
	}

	@Transactional
	public StockReservationResponse reserveStock(StockReservationRequest request) {
		Inventory inventory = getInventoryForUpdate(
				request.productId(), request.sellerId(), request.warehouseId());
		if (inventory.getAvailableQuantity() < request.quantity()) {
			throw new InsufficientStockException(request.productId());
		}

		inventory.setAvailableQuantity(inventory.getAvailableQuantity() - request.quantity());
		inventory.setReservedQuantity(addQuantity(inventory.getReservedQuantity(), request.quantity()));//adding the current + new reserved quantity
		inventory.setUpdatedAt(LocalDateTime.now());
		inventoryRepository.save(inventory);

		LocalDateTime now = LocalDateTime.now();
		StockReservation reservation = new StockReservation();
		reservation.setOrderId(request.orderId());
		reservation.setOrderItemId(request.orderItemId());
		reservation.setProductId(request.productId());
		reservation.setSellerId(request.sellerId());
		reservation.setWarehouseId(request.warehouseId());
		reservation.setQuantity(request.quantity());
		reservation.setReservationStatus(ReservationStatus.RESERVED);
		reservation.setCreatedAt(now);
		reservationRepository.save(reservation);
		recordTransaction(inventory, request.orderId(), request.quantity(),
				InventoryTransactionType.STOCK_RESERVED, "Stock reserved");
		return StockReservationResponse.from(reservation);
		//from is a static factory method on StockReservationResponse. It likely copies the relevant values from the reservation entity into a response object, so the service can return response data rather than the entity itself.
	}

	@Transactional
	public void releaseStock(Long orderId) {
		List<StockReservation> reservations = getReservationsForUpdate(orderId);
		if (reservations.stream().anyMatch(r -> r.getReservationStatus() != ReservationStatus.RESERVED)) {
			throw new InvalidReservationStateException(orderId);
		}

		for (StockReservation reservation : reservations) {
			Inventory inventory = getInventoryForUpdate(
					reservation.getProductId(), reservation.getSellerId(), reservation.getWarehouseId());
			inventory.setAvailableQuantity(addQuantity(inventory.getAvailableQuantity(), reservation.getQuantity()));
			inventory.setReservedQuantity(inventory.getReservedQuantity() - reservation.getQuantity());
			inventory.setUpdatedAt(LocalDateTime.now());
			inventoryRepository.save(inventory);
			reservation.setReservationStatus(ReservationStatus.RELEASED);
			recordTransaction(inventory, orderId, reservation.getQuantity(),
					InventoryTransactionType.STOCK_RELEASED, "Reservation released");
		}
		reservationRepository.saveAll(reservations);
	}

	@Transactional
	public void confirmStockReservation(Long orderId) {
		List<StockReservation> reservations = getReservationsForUpdate(orderId);
		if (reservations.stream().anyMatch(r -> r.getReservationStatus() != ReservationStatus.RESERVED)) {
			throw new InvalidReservationStateException(orderId);
		}

		for (StockReservation reservation : reservations) {
			Inventory inventory = getInventoryForUpdate(
					reservation.getProductId(), reservation.getSellerId(), reservation.getWarehouseId());
			inventory.setReservedQuantity(inventory.getReservedQuantity() - reservation.getQuantity());
			inventory.setUpdatedAt(LocalDateTime.now());
			inventoryRepository.save(inventory);
			reservation.setReservationStatus(ReservationStatus.CONFIRMED);
			recordTransaction(inventory, orderId, reservation.getQuantity(),
					InventoryTransactionType.STOCK_DEDUCTED, "Reservation confirmed");
		}
		reservationRepository.saveAll(reservations);
	}

	private Inventory newInventory(InventoryRequest request) {
		Inventory inventory = new Inventory();
		inventory.setProductId(request.productId());
		inventory.setSellerId(request.sellerId());
		inventory.setWarehouseId(request.warehouseId());
		inventory.setAvailableQuantity(0);
		inventory.setReservedQuantity(0);
		return inventory;
	}

	private Inventory getInventoryForUpdate(String productId, Long sellerId, Long warehouseId) {
		return inventoryRepository.findForUpdate(productId, sellerId, warehouseId)
				.orElseThrow(() -> new InventoryNotFoundException(productId));
	}

	private List<StockReservation> getReservationsForUpdate(Long orderId) {
		List<StockReservation> reservations = reservationRepository.findAllForUpdateByOrderId(orderId)
				.stream()
				.sorted(Comparator.comparing(StockReservation::getProductId)
						.thenComparing(StockReservation::getSellerId)
						.thenComparing(StockReservation::getWarehouseId))
				.toList();
		if (reservations.isEmpty()) {
			throw new ReservationNotFoundException(orderId);
		}
		return reservations;
	}

	private int addQuantity(int current, int addition) {
		if (addition > Integer.MAX_VALUE - current) {
			throw new IllegalArgumentException("stock quantity exceeds the supported maximum");
		}
		return current + addition;
	}

	private void recordTransaction(
			Inventory inventory,
			Long orderId,
			int quantity,
			InventoryTransactionType type,
			String remarks) {
		InventoryTransaction transaction = new InventoryTransaction();
		transaction.setProductId(inventory.getProductId());
		transaction.setSellerId(inventory.getSellerId());
		transaction.setWarehouseId(inventory.getWarehouseId());
		transaction.setOrderId(orderId);
		transaction.setQuantity(quantity);
		transaction.setTransactionType(type);
		transaction.setRemarks(remarks);
		transaction.setCreatedAt(LocalDateTime.now());
		transactionRepository.save(transaction);
	}
}
