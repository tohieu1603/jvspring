package com.example.catalog_service.exception;

import com.microservices.common.exception.ResourceAlreadyExistsException;

public class ProductAlreadyExistsException extends ResourceAlreadyExistsException {
    public ProductAlreadyExistsException(String sku) {
        super("Product", "SKU: " + sku);
    }
}
