package com.example.product_service.domain.service;

import com.example.product_service.domain.event.DomainEvent;

/**
 * Interface for publishing domain events.
 */
public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
