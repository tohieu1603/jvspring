package com.example.shipping_service.exception;

public class ShipmentAccessDeniedException extends RuntimeException {

    public ShipmentAccessDeniedException(Long id) {
        super("Access denied to shipment: " + id);
    }
}
