package com.example.auth_service.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base class for all Domain Events
 * Domain events represent something that happened in the domain
 */
public abstract class DomainEvent {

    private final String eventId;
    private final Instant occurredOn;

    protected DomainEvent(Instant occurredOn) {
        this.eventId = UUID.randomUUID().toString();
        this.occurredOn = occurredOn != null ? occurredOn : Instant.now();
    }

    public String getEventId() {
        return eventId;
    }

    public Instant getOccurredOn() {
        return occurredOn;
    }

    public String getEventType() {
        return this.getClass().getSimpleName();
    }

    @Override
    public String toString() {
        return getEventType() + "{" +
               "eventId='" + eventId + '\'' +
               ", occurredOn=" + occurredOn +
               '}';
    }
}
