package com.example.auth_service.domain.event;

/**
 * Domain Event Publisher interface
 * Allows domain to publish events without knowing infrastructure
 */
public interface DomainEventPublisher {
    /**
     * Publish a single domain event
     */
    void publish(DomainEvent event);

    /**
     * Publish multiple domain events
     */
    default void publishAll(Iterable<DomainEvent> events) {
        events.forEach(this::publish);
    }
}
