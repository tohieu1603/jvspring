package com.example.catalog_service.domain.service;

import com.example.catalog_service.domain.event.DomainEvent;

/**
 * Interface for publishing domain events.
 */
public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
