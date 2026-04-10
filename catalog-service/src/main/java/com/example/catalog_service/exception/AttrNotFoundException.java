package com.example.catalog_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class AttrNotFoundException extends ResourceNotFoundException {
    public AttrNotFoundException(Long id) {
        super("Attribute", id);
    }

    public AttrNotFoundException(String identifier) {
        super("Attribute not found: " + identifier);
    }
}
