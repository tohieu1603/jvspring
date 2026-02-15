package com.example.inventory_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class InventoryNotFoundException extends ResourceNotFoundException {
    public InventoryNotFoundException(Long productId) {
        super("Inventory for product", productId);
    }
    public InventoryNotFoundException(String message) {
        super(message);
    }
}
