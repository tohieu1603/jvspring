package com.example.user_profile_service.exception;

import com.microservices.common.exception.ResourceNotFoundException;

public class ProfileNotFoundException extends ResourceNotFoundException {

    public ProfileNotFoundException(Long userId) {
        super("Profile", userId);
    }

    public ProfileNotFoundException(String message) {
        super(message);
    }
}
