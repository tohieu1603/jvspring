package com.example.user_profile_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class AddressNotFoundException extends ResourceNotFoundException {

    public AddressNotFoundException(Long addressId) {
        super("Address", addressId);
    }

    public AddressNotFoundException(String message) {
        super(message);
    }
}
