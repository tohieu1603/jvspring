package com.example.product_service.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base interface for domain events.
 */
public interface DomainEvent {
    String eventId();
    Instant occurredOn();
    String eventType();
}
