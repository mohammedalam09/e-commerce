package com.ecommerce.shipping.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecommerce.shipping.entity.Shipment;

public interface ShipmentRepository extends MongoRepository<Shipment, String> {

    List<Shipment> findAllByOrderIdOrderByCreatedAtAsc(Long orderId);

    Optional<Shipment> findFirstByOrderReference(UUID orderReference);

    List<Shipment> findAllByOrderReferenceOrderByCreatedAtAsc(UUID orderReference);

    Optional<Shipment> findByTrackingNumber(String trackingNumber);
}
