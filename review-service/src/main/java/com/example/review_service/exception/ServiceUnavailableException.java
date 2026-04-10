package com.example.review_service.exception;

/**
 * Thrown when a downstream service (order-service, catalog-service, etc.)
 * cannot be reached. Callers decide whether to block or allow the operation.
 */
public class ServiceUnavailableException extends RuntimeException {

    private final String serviceName;

    public ServiceUnavailableException(String serviceName) {
        super("Service unavailable: " + serviceName);
        this.serviceName = serviceName;
    }

    public String getServiceName() {
        return serviceName;
    }
}
