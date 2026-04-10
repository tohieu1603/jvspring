package com.example.catalog_service.infrastructure.event;

import com.example.catalog_service.domain.event.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Listens to Spring domain events and forwards them to Kafka topic 'catalog-events'.
 * Works alongside SpringDomainEventPublisher — Spring fires the event, this class
 * picks it up and re-publishes to Kafka for cross-service consumption.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KafkaDomainEventPublisher {

    static final String TOPIC = "catalog-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Async
    @EventListener
    public void onDomainEvent(DomainEvent event) {
        kafkaTemplate.send(TOPIC, event.eventId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish catalog event {} to Kafka: {}", event.eventType(), ex.getMessage());
                    } else {
                        log.debug("Published catalog event {} to Kafka", event.eventType());
                    }
                });
    }
}
