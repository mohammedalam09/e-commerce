package com.ecommerce.inventory.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecommerce.inventory.dto.InventoryRequest;
import com.ecommerce.inventory.dto.StockResponse;
import com.ecommerce.inventory.dto.StockReservationRequest;
import com.ecommerce.inventory.dto.StockReservationResponse;
import com.ecommerce.inventory.entity.Inventory;
import com.ecommerce.inventory.entity.InventoryTransaction;
import com.ecommerce.inventory.entity.ReservationStatus;
import com.ecommerce.inventory.entity.StockReservation;
import com.ecommerce.inventory.exception.InsufficientStockException;
import com.ecommerce.inventory.repository.InventoryRepository;
import com.ecommerce.inventory.entity.InventoryProduct;
import com.ecommerce.inventory.repository.InventoryProductRepository;
import com.ecommerce.inventory.repository.InventoryTransactionRepository;
import com.ecommerce.inventory.repository.StockReservationRepository;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

	@Mock
	private InventoryRepository inventoryRepository;
	@Mock
	private InventoryTransactionRepository transactionRepository;
	@Mock
	private StockReservationRepository reservationRepository;
	@Mock
	private InventoryProductRepository inventoryProductRepository;

	private InventoryService inventoryService;

	@BeforeEach
	void setUp() {
		inventoryService = new InventoryService(
				inventoryRepository,
				transactionRepository,
				reservationRepository,
				inventoryProductRepository);
	}

	@Test
	void getTotalAvailableStockReturnsQuantityAcrossLocations() {
		when(inventoryRepository.sumAvailableQuantityByProductId("item-1")).thenReturn(25L);

		StockResponse response = inventoryService.getTotalAvailableStock("item-1");

		assertEquals("item-1", response.productId());
		assertEquals(25L, response.availableQuantity());
	}

	@Test
	void addStockCreatesInventoryWithRequestedQuantity() {
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.empty());
		when(inventoryRepository.save(any(Inventory.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(inventoryProductRepository.findByProductId("item-1")).thenReturn(Optional.empty());
		when(inventoryProductRepository.sumAvailableQuantityByProductId("item-1")).thenReturn(7L);

		Inventory inventory = inventoryService.addStock(new InventoryRequest("item-1", 10L, 20L, 7));

		assertEquals(7, inventory.getAvailableQuantity());
		assertEquals(0, inventory.getReservedQuantity());
		verify(transactionRepository).save(any(InventoryTransaction.class));
		var saved = org.mockito.ArgumentCaptor.forClass(InventoryProduct.class);
		verify(inventoryProductRepository).save(saved.capture());
		assertEquals("item-1", saved.getValue().getProductId());
		assertEquals("SKU-item-1", saved.getValue().getSku());
		assertEquals(7, saved.getValue().getAvailableQuantity());
	}

	@Test
	void reserveMovesQuantityFromAvailableToReserved() {
		Inventory inventory = inventory(8, 2);
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.of(inventory));
		when(reservationRepository.save(any(StockReservation.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		StockReservationResponse reservation = inventoryService.reserveStock(
				new StockReservationRequest(100L, 200L, "item-1", 10L, 20L, 3));

		assertEquals(5, inventory.getAvailableQuantity());
		assertEquals(5, inventory.getReservedQuantity());
		assertEquals(20L, reservation.warehouseId());
		assertEquals(ReservationStatus.RESERVED, reservation.reservationStatus());
	}

	@Test
	void reserveRejectsInsufficientAvailableQuantity() {
		Inventory inventory = inventory(2, 0);
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.of(inventory));

		assertThrows(InsufficientStockException.class, () -> inventoryService.reserveStock(
				new StockReservationRequest(100L, 200L, "item-1", 10L, 20L, 3)));

		assertEquals(2, inventory.getAvailableQuantity());
		assertEquals(0, inventory.getReservedQuantity());
	}

	@Test
	void updateStockCanSetAvailableStockBelowReservedQuantity() {
		Inventory inventory = inventory(4, 3);
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.of(inventory));

		inventoryService.updateStock(new InventoryRequest("item-1", 10L, 20L, 0));

		assertEquals(0, inventory.getAvailableQuantity());
		assertEquals(3, inventory.getReservedQuantity());
	}

	@Test
	void releaseRestoresStockAndMarksReservationReleased() {
		Inventory inventory = inventory(4, 3);
		StockReservation reservation = reservation(3);
		when(reservationRepository.findAllForUpdateByOrderId(100L)).thenReturn(List.of(reservation));
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.of(inventory));

		inventoryService.releaseStock(100L);

		assertEquals(7, inventory.getAvailableQuantity());
		assertEquals(0, inventory.getReservedQuantity());
		assertEquals(ReservationStatus.RELEASED, reservation.getReservationStatus());
	}

	@Test
	void confirmConsumesReservedStockAndMarksReservationConfirmed() {
		Inventory inventory = inventory(4, 3);
		StockReservation reservation = reservation(3);
		when(reservationRepository.findAllForUpdateByOrderId(100L)).thenReturn(List.of(reservation));
		when(inventoryRepository.findForUpdate("item-1", 10L, 20L)).thenReturn(Optional.of(inventory));

		inventoryService.confirmStockReservation(100L);

		assertEquals(4, inventory.getAvailableQuantity());
		assertEquals(0, inventory.getReservedQuantity());
		assertEquals(ReservationStatus.CONFIRMED, reservation.getReservationStatus());
	}

	private Inventory inventory(int available, int reserved) {
		Inventory inventory = new Inventory();
		inventory.setInventoryId(1L);
		inventory.setProductId("item-1");
		inventory.setSellerId(10L);
		inventory.setWarehouseId(20L);
		inventory.setAvailableQuantity(available);
		inventory.setReservedQuantity(reserved);
		return inventory;
	}

	private StockReservation reservation(int quantity) {
		StockReservation reservation = new StockReservation();
		reservation.setOrderId(100L);
		reservation.setOrderItemId(200L);
		reservation.setProductId("item-1");
		reservation.setSellerId(10L);
		reservation.setWarehouseId(20L);
		reservation.setQuantity(quantity);
		reservation.setReservationStatus(ReservationStatus.RESERVED);
		return reservation;
	}
}
