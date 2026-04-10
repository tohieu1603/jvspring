package com.example.payment_service.infrastructure.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Publishes payment domain events to Kafka. */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventPublisher {

    static final String TOPIC = "payment-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Async
    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        kafkaTemplate.send(TOPIC, event.getPaymentId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish PAYMENT_COMPLETED event paymentId={}: {}", event.getPaymentId(), ex.getMessage());
                    } else {
                        log.debug("Published PAYMENT_COMPLETED event paymentId={}", event.getPaymentId());
                    }
                });
    }
}
