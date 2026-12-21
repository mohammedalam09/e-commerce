package com.ecommerce.shipping.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecommerce.shipping.dto.UpdateShipmentStatusRequest;
import com.ecommerce.shipping.entity.Shipment;
import com.ecommerce.shipping.entity.ShipmentStatus;
import com.ecommerce.shipping.entity.ShipmentTracking;
import com.ecommerce.shipping.exception.ShipmentStateException;
import com.ecommerce.shipping.kafka.ShippingProducer;
import com.ecommerce.shipping.repository.ShipmentRepository;

@ExtendWith(MockitoExtension.class)
class ShippingServiceTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private ShippingProducer shippingProducer;

    @InjectMocks
    private ShippingService shippingService;

    @Test
    void recordsRepeatedStatusWhenTrackingDetailsChange() {
        Shipment shipment = shipment(ShipmentStatus.IN_TRANSIT);
        shipment.getTrackingHistory().add(new ShipmentTracking(
                ShipmentStatus.IN_TRANSIT.name(), "Distribution center A", "Arrived", LocalDateTime.now()));
        when(shipmentRepository.findById("shipment-1")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);

        shippingService.updateShipmentStatus(
                "shipment-1",
                new UpdateShipmentStatusRequest(
                        ShipmentStatus.IN_TRANSIT, "Distribution center B", "Departed"));

        assertEquals(3, shipment.getTrackingHistory().size());
        assertEquals("Distribution center B",
                shipment.getTrackingHistory().getLast().getCurrentLocation());
        verify(shippingProducer).publish(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsTransitionsOutOfDeliveredState() {
        Shipment shipment = shipment(ShipmentStatus.DELIVERED);
        when(shipmentRepository.findById("shipment-1")).thenReturn(Optional.of(shipment));

        assertThrows(ShipmentStateException.class, () -> shippingService.updateShipmentStatus(
                "shipment-1",
                new UpdateShipmentStatusRequest(ShipmentStatus.RETURNED, "Depot", "Returned")));

        verify(shipmentRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(shippingProducer, never()).publish(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void setsDeliveredTimestampWhenMarkedDelivered() {
        Shipment shipment = shipment(ShipmentStatus.OUT_FOR_DELIVERY);
        when(shipmentRepository.findById("shipment-1")).thenReturn(Optional.of(shipment));
        when(shipmentRepository.save(shipment)).thenReturn(shipment);

        shippingService.updateShipmentStatus(
                "shipment-1",
                new UpdateShipmentStatusRequest(ShipmentStatus.DELIVERED, "Customer address", "Delivered"));

        assertNotNull(shipment.getDeliveredAt());
        assertEquals(ShipmentStatus.DELIVERED, shipment.getShipmentStatus());
    }

    private Shipment shipment(ShipmentStatus status) {
        Shipment shipment = new Shipment();
        shipment.setId("shipment-1");
        shipment.setShipmentNumber("SHP-1");
        shipment.setOrderId(20L);
        shipment.setShipmentStatus(status);
        shipment.setTrackingHistory(new ArrayList<>(List.of(
                new ShipmentTracking(status.name(), null, "Current status", LocalDateTime.now()))));
        return shipment;
    }
}
