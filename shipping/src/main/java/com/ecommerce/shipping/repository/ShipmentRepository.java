package com.ecommerce.shipping.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecommerce.shipping.entity.Shipment;

public interface ShipmentRepository extends MongoRepository<Shipment, String> {

    List<Shipment> findAllByOrderIdOrderByCreatedAtAsc(Long orderId);

    Optional<Shipment> findByTrackingNumber(String trackingNumber);
}
