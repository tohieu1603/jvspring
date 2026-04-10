package com.example.shipping_service.exception;

public class ShipmentNotFoundException extends RuntimeException {

    public ShipmentNotFoundException(Long id) {
        super("Shipment not found with id: " + id);
    }

    public ShipmentNotFoundException(String identifier) {
        super("Shipment not found: " + identifier);
    }
}
