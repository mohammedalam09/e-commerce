package com.ecommerce.shipping.exception;

public class ShipmentNotFoundException extends RuntimeException {

    public ShipmentNotFoundException(String identifier) {
        super("Shipment " + identifier + " was not found");
    }
}
