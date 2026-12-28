package com.ecommerce.shipping.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ecommerce.shipping.dto.CarrierTrackingEvent;
import com.ecommerce.shipping.dto.CarrierCreateShipmentRequest;
import com.ecommerce.shipping.dto.CarrierShipmentResponse;
import com.ecommerce.shipping.dto.CreateShipmentRequest;
import com.ecommerce.shipping.dto.OrderShippingCommand;
import com.ecommerce.shipping.dto.ShipmentLine;
import com.ecommerce.shipping.dto.ShipmentEvent;
import com.ecommerce.shipping.dto.ShipmentTrackingResponse;
import com.ecommerce.shipping.dto.UpdateShipmentStatusRequest;
import com.ecommerce.shipping.entity.Shipment;
import com.ecommerce.shipping.entity.ShipmentStatus;
import com.ecommerce.shipping.entity.ShipmentTracking;
import com.ecommerce.shipping.exception.ShipmentNotFoundException;
import com.ecommerce.shipping.exception.ShipmentStateException;
import com.ecommerce.shipping.kafka.ShippingProducer;
import com.ecommerce.shipping.repository.ShipmentRepository;
import com.ecommerce.shipping.client.CarrierClient;

@Service
public class ShippingService {

    private final ShipmentRepository shipmentRepository;
    private final ShippingProducer shippingProducer;
    private final CarrierClient carrierClient;

    public ShippingService(
            ShipmentRepository shipmentRepository,
            ShippingProducer shippingProducer,
            CarrierClient carrierClient) {
        this.shipmentRepository = shipmentRepository;
        this.shippingProducer = shippingProducer;
        this.carrierClient = carrierClient;
    }

    public Shipment createShipment(CreateShipmentRequest request) {
        if (request.orderItemIds().stream().distinct().count() != request.orderItemIds().size()) {
            throw new IllegalArgumentException("orderItemIds must not contain duplicates");
        }

        LocalDateTime now = LocalDateTime.now();
        Shipment shipment = new Shipment();
        shipment.setShipmentNumber("SHP-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        shipment.setTrackingNumber("TRK-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        shipment.setOrderId(request.orderId());
        shipment.setSellerId(request.sellerId());
        shipment.setOrderItemIds(List.copyOf(request.orderItemIds()));
        shipment.setCourierId(request.courierId());
        shipment.setShippingAddress(request.shippingAddress().toEntity());
        shipment.setShipmentStatus(ShipmentStatus.SHIPMENT_CREATED);
        shipment.setEstimatedDeliveryDate(request.estimatedDeliveryDate());
        shipment.setCreatedAt(now);
        shipment.setTrackingHistory(new ArrayList<>(List.of(new ShipmentTracking(
                ShipmentStatus.SHIPMENT_CREATED.name(),
                null,
                "Shipment created",
                now))));

        shipment = shipmentRepository.save(shipment);
        publishEvent("SHIPMENT_CREATED", shipment, now);
        return shipment;
    }

    public Shipment createShipment(OrderShippingCommand request) {
        if (request.orderId() == null || request.customerId() == null || request.address() == null
                || request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("Shipment command requires an order, customer, address, and items");
        }
        if (request.items().stream().anyMatch(item -> item.productId() == null || item.quantity() <= 0)) {
            throw new IllegalArgumentException("Shipment command contains an invalid item");
        }

        var existing = shipmentRepository.findFirstByOrderReference(request.orderId());
        if (existing.isPresent()) {
            publishEvent("SHIPMENT_CREATED", existing.get(), existing.get().getCreatedAt());
            return existing.get();
        }

        CarrierShipmentResponse carrier = carrierClient.createShipment(new CarrierCreateShipmentRequest(
                request.orderId(),
                request.customerId(),
                request.customerEmail(),
                request.customerPhone(),
                request.items(),
                request.address()));

        LocalDateTime now = LocalDateTime.now();
        Shipment shipment = new Shipment();
        shipment.setShipmentNumber("SHP-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        shipment.setOrderReference(request.orderId());
        shipment.setCustomerReference(request.customerId());
        shipment.setCustomerEmail(request.customerEmail());
        shipment.setCustomerPhone(request.customerPhone());
        shipment.setItems(request.items().stream()
                .map(item -> new ShipmentLine(item.productId(), item.quantity()))
                .toList());
        shipment.setCourierId(carrier.courierId());
        shipment.setTrackingNumber(carrier.trackingNumber());
        shipment.setShippingAddress(toAddress(request.address()));
        shipment.setShipmentStatus(ShipmentStatus.SHIPMENT_CREATED);
        shipment.setEstimatedDeliveryDate(carrier.estimatedDeliveryDate());
        shipment.setCreatedAt(now);
        shipment.setTrackingHistory(new ArrayList<>(List.of(new ShipmentTracking(
                ShipmentStatus.SHIPMENT_CREATED.name(),
                null,
                "Shipment created with " + carrier.courierId(),
                now))));

        shipment = shipmentRepository.save(shipment);
        publishEvent("SHIPMENT_CREATED", shipment, now);
        return shipment;
    }

    public Shipment getShipment(String shipmentId) {
        return findShipment(shipmentId);
    }

    public List<Shipment> getShipmentsByOrder(Long orderId) {
        return shipmentRepository.findAllByOrderIdOrderByCreatedAtAsc(orderId);
    }

    public List<Shipment> getShipmentsByOrderReference(UUID orderId) {
        return shipmentRepository.findAllByOrderReferenceOrderByCreatedAtAsc(orderId);
    }

    public ShipmentTrackingResponse getShipmentByTrackingNumber(String trackingNumber) {
        Shipment shipment = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException(trackingNumber));
        return ShipmentTrackingResponse.from(shipment);
    }

    public Shipment updateShipmentStatus(String shipmentId, UpdateShipmentStatusRequest request) {
        return updateShipmentStatus(shipmentId, request, LocalDateTime.now());
    }

    public Shipment updateShipmentStatus(String shipmentId, CarrierTrackingEvent event) {
        if (!shipmentId.equals(event.shipmentId())) {
            throw new IllegalArgumentException("shipmentId in the event must match the shipment ID");
        }
        LocalDateTime eventTime = event.eventTime() == null ? LocalDateTime.now() : event.eventTime();
        return updateShipmentStatus(
                shipmentId,
                new UpdateShipmentStatusRequest(event.status(), event.currentLocation(), event.description()),
                eventTime);
    }

    private Shipment updateShipmentStatus(
            String shipmentId,
            UpdateShipmentStatusRequest request,
            LocalDateTime eventTime) {
        Shipment shipment = findShipment(shipmentId);
        boolean sameStatus = shipment.getShipmentStatus() == request.status();
        if (!sameStatus && !canTransitionTo(shipment.getShipmentStatus(), request.status())) {
            throw new ShipmentStateException(
                    "Shipment cannot transition from " + shipment.getShipmentStatus() + " to " + request.status());
        }

        if (shipment.getTrackingHistory() == null) {
            shipment.setTrackingHistory(new ArrayList<>());
        }
        ShipmentTracking latestTracking = shipment.getTrackingHistory().isEmpty()
                ? null
                : shipment.getTrackingHistory().getLast();
        if (sameStatus && latestTracking != null
                && request.status().name().equals(latestTracking.getTrackingStatus())
                && java.util.Objects.equals(request.currentLocation(), latestTracking.getCurrentLocation())
                && java.util.Objects.equals(request.description(), latestTracking.getDescription())) {
            return shipment;
        }

        shipment.setShipmentStatus(request.status());
        if (request.status() == ShipmentStatus.DELIVERED && shipment.getDeliveredAt() == null) {
            shipment.setDeliveredAt(eventTime);
        }
        shipment.getTrackingHistory().add(new ShipmentTracking(
                request.status().name(),
                request.currentLocation(),
                request.description(),
                eventTime));

        shipment = shipmentRepository.save(shipment);
        publishEvent("SHIPMENT_STATUS_UPDATED", shipment, eventTime);
        return shipment;
    }

    private Shipment findShipment(String shipmentId) {
        return shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ShipmentNotFoundException(shipmentId));
    }

    private boolean canTransitionTo(ShipmentStatus current, ShipmentStatus next) {
        return switch (current) {
            case SHIPMENT_CREATED -> next == ShipmentStatus.PICKUP_SCHEDULED
                    || next == ShipmentStatus.PICKED_UP;
            case PICKUP_SCHEDULED -> next == ShipmentStatus.PICKED_UP
                    || next == ShipmentStatus.DELIVERY_FAILED
                    || next == ShipmentStatus.RETURNED;
            case PICKED_UP -> next == ShipmentStatus.IN_TRANSIT
                    || next == ShipmentStatus.DELIVERY_FAILED
                    || next == ShipmentStatus.RETURNED;
            case IN_TRANSIT -> next == ShipmentStatus.OUT_FOR_DELIVERY
                    || next == ShipmentStatus.DELIVERY_FAILED
                    || next == ShipmentStatus.RETURNED;
            case OUT_FOR_DELIVERY -> next == ShipmentStatus.DELIVERED
                    || next == ShipmentStatus.DELIVERY_FAILED
                    || next == ShipmentStatus.IN_TRANSIT
                    || next == ShipmentStatus.RETURNED;
            case DELIVERY_FAILED -> next == ShipmentStatus.PICKUP_SCHEDULED
                    || next == ShipmentStatus.OUT_FOR_DELIVERY
                    || next == ShipmentStatus.RETURNED;
            case DELIVERED, RETURNED -> false;
        };
    }

    private void publishEvent(String eventType, Shipment shipment, LocalDateTime occurredAt) {
        shippingProducer.publish(new ShipmentEvent(
                eventType,
                shipment.getId(),
                shipment.getShipmentNumber(),
                shipment.getOrderId(),
                shipment.getShipmentStatus(),
                occurredAt,
                shipment.getOrderReference(),
                shipment.getCustomerReference(),
                shipment.getCustomerEmail(),
                shipment.getCustomerPhone(),
                shipment.getTrackingNumber()));
    }

    private com.ecommerce.shipping.entity.ShippingAddress toAddress(OrderShippingCommand.Address address) {
        com.ecommerce.shipping.entity.ShippingAddress entity =
                new com.ecommerce.shipping.entity.ShippingAddress();
        entity.setRecipientName(address.recipientName());
        entity.setPhoneNumber(address.phoneNumber());
        entity.setAddressLine1(address.addressLine1());
        entity.setAddressLine2(address.addressLine2());
        entity.setCity(address.city());
        entity.setState(address.stateProvince());
        entity.setCountry(address.country());
        entity.setPostalCode(address.postalCode());
        return entity;
    }
}
