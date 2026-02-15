package com.example.product_service.infrastructure.event;

import com.example.product_service.domain.event.DomainEvent;
import com.example.product_service.domain.service.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Spring-based implementation of DomainEventPublisher.
 * Uses Spring's ApplicationEventPublisher for in-process events.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SpringDomainEventPublisher implements DomainEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    @Override
    public void publish(DomainEvent event) {
        log.info("Publishing domain event: {} - {}", event.eventType(), event.eventId());
        eventPublisher.publishEvent(event);
    }
}
