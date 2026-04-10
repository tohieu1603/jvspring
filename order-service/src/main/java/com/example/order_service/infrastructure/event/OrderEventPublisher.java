package com.example.order_service.infrastructure.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Publishes order domain events to Kafka. */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventPublisher {

    static final String TOPIC = "order-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Async
    public void publishOrderPlaced(OrderPlacedEvent event) {
        kafkaTemplate.send(TOPIC, event.getOrderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ORDER_PLACED event orderId={}: {}", event.getOrderId(), ex.getMessage());
                    } else {
                        log.debug("Published ORDER_PLACED event orderId={}", event.getOrderId());
                    }
                });
    }

    @Async
    public void publishOrderCancelled(OrderCancelledEvent event) {
        kafkaTemplate.send(TOPIC, event.getOrderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ORDER_CANCELLED event orderId={}: {}", event.getOrderId(), ex.getMessage());
                    } else {
                        log.debug("Published ORDER_CANCELLED event orderId={}", event.getOrderId());
                    }
                });
    }

    @Async
    public void publishOrderReturnRequested(OrderReturnRequestedEvent event) {
        kafkaTemplate.send(TOPIC, event.getOrderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ORDER_RETURN_REQUESTED event orderId={}: {}", event.getOrderId(), ex.getMessage());
                    } else {
                        log.debug("Published ORDER_RETURN_REQUESTED event orderId={}", event.getOrderId());
                    }
                });
    }

    @Async
    public void publishOrderReturned(OrderReturnedEvent event) {
        kafkaTemplate.send(TOPIC, event.getOrderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish ORDER_RETURNED event orderId={}: {}", event.getOrderId(), ex.getMessage());
                    } else {
                        log.debug("Published ORDER_RETURNED event orderId={}", event.getOrderId());
                    }
                });
    }
}
