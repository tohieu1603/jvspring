package com.microservices.common.exception;

/**
 * Generic exception for resource already exists scenarios.
 */
public class ResourceAlreadyExistsException extends BusinessException {

    public ResourceAlreadyExistsException(String resourceName, Object identifier) {
        super(ErrorCode.RESOURCE_ALREADY_EXISTS, String.format("%s already exists with: %s", resourceName, identifier));
    }

    public ResourceAlreadyExistsException(String message) {
        super(ErrorCode.RESOURCE_ALREADY_EXISTS, message);
    }
}
