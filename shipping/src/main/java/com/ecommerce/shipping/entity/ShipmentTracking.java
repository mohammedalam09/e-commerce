package com.ecommerce.shipping.entity;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentTracking {
    private String trackingStatus;

    private String currentLocation;

    private String description;

    private LocalDateTime eventTime;
}
