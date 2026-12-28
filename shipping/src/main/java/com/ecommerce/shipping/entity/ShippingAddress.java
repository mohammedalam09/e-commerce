package com.ecommerce.shipping.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor

public class ShippingAddress {
private String addressLine2;

private String recipientName;

    private String phoneNumber;

    private String addressLine1;

    private String city;

    private String state;

    private String country;

    private String postalCode;
}
