package com.ecommerce.shipping.entity;

import org.springframework.data.mongodb.core.mapping.Document;

import org.springframework.data.annotation.Id;
import lombok.Data;

@Document(collection = "couriers")
@Data
public class Courier {
   @Id
    private String id;

    private String courierName;

    private String contactNumber;

    private String trackingApiUrl;

    private Boolean active;

}
