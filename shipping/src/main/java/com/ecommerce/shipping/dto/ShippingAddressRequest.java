package com.ecommerce.shipping.dto;

import com.ecommerce.shipping.entity.ShippingAddress;

import jakarta.validation.constraints.NotBlank;

public record ShippingAddressRequest(
        @NotBlank String recipientName,
        @NotBlank String phoneNumber,
        @NotBlank String addressLine1,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String country,
        @NotBlank String postalCode) {

    public ShippingAddress toEntity() {
        ShippingAddress address = new ShippingAddress();
        address.setRecipientName(recipientName);
        address.setPhoneNumber(phoneNumber);
        address.setAddressLine1(addressLine1);
        address.setCity(city);
        address.setState(state);
        address.setCountry(country);
        address.setPostalCode(postalCode);
        return address;
    }
}
