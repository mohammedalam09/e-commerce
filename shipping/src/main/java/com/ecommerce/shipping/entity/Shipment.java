package com.ecommerce.shipping.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import com.ecommerce.shipping.dto.ShipmentLine;
import lombok.Data;
@Document(collection = "shipments")
@Data
public class Shipment {
  @Id
    private String id;

    private String shipmentNumber;

    private Long orderId;

    private UUID orderReference;

    private UUID customerReference;

    private String customerEmail;

    private String customerPhone;

    private Long sellerId;

    private List<Long> orderItemIds;

    private List<ShipmentLine> items;

    private String courierId;

    private String trackingNumber;

    private List<ShipmentTracking> trackingHistory;

    private ShippingAddress shippingAddress;

    private ShipmentStatus shipmentStatus;

    private LocalDate estimatedDeliveryDate;

    private LocalDateTime deliveredAt;

    private LocalDateTime createdAt;
}
