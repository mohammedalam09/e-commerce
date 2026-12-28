package com.ecommerce.shipping.dto;

import com.ecommerce.shipping.entity.ShippingAddress;

import jakarta.validation.constraints.NotBlank;

public record ShippingAddressRequest(
        @NotBlank String recipientName,
        @NotBlank String phoneNumber,
        @NotBlank String addressLine1,
        String addressLine2,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String country,
        @NotBlank String postalCode) {

    public ShippingAddressRequest(
            String recipientName,
            String phoneNumber,
            String addressLine1,
            String city,
            String state,
            String country,
            String postalCode) {
        this(recipientName, phoneNumber, addressLine1, null, city, state, country, postalCode);
    }

    public ShippingAddress toEntity() {
        ShippingAddress address = new ShippingAddress();
        address.setRecipientName(recipientName);
        address.setPhoneNumber(phoneNumber);
        address.setAddressLine1(addressLine1);
        address.setAddressLine2(addressLine2);
        address.setCity(city);
        address.setState(state);
        address.setCountry(country);
        address.setPostalCode(postalCode);
        return address;
    }
}
