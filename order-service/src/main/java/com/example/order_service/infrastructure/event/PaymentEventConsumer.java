package com.example.order_service.infrastructure.event;

import com.example.order_service.domain.Order;
import com.example.order_service.domain.OrderStatus;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Consumes payment domain events from Kafka topic "payment-events".
 *
 * <p>Handles:
 * <ul>
 *   <li>PAYMENT_COMPLETED — advances order through PAYMENT_COMPLETED → CONFIRMED</li>
 *   <li>PAYMENT_FAILED    — cancels order and releases inventory (if not already terminal)</li>
 * </ul>
 *
 * <p>Idempotency: each handler checks the current order status before transitioning,
 * so replayed messages are safely ignored.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private static final String EVENT_TYPE_COMPLETED = "PAYMENT_COMPLETED";
    private static final String EVENT_TYPE_FAILED = "PAYMENT_FAILED";

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment-events", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void handlePaymentEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            String eventType = root.path("eventType").asText();
            // orderId is stored as a string in PaymentCompletedEvent
            String orderIdStr = root.path("orderId").asText();

            if (orderIdStr.isBlank()) {
                log.warn("Received payment event with missing orderId, skipping: {}", message);
                return;
            }

            Long orderId;
            try {
                orderId = Long.parseLong(orderIdStr);
            } catch (NumberFormatException e) {
                log.warn("Received payment event with non-numeric orderId '{}', skipping", orderIdStr);
                return;
            }

            switch (eventType) {
                case EVENT_TYPE_COMPLETED -> handlePaymentCompleted(orderId, root);
                case EVENT_TYPE_FAILED    -> handlePaymentFailed(orderId, root);
                default -> log.debug("Ignoring unknown payment event type '{}' for order {}", eventType, orderId);
            }

        } catch (Exception e) {
            log.error("Failed to process payment event: {}", e.getMessage(), e);
            // Do not rethrow — prevents Kafka consumer from stalling on a bad message
        }
    }

    /**
     * Advances order to PAYMENT_COMPLETED then CONFIRMED.
     * Idempotent: skipped if order is already CONFIRMED or in a terminal state.
     */
    private void handlePaymentCompleted(Long orderId, JsonNode root) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isEmpty()) {
            log.warn("PAYMENT_COMPLETED received for unknown orderId={}, skipping", orderId);
            return;
        }

        Order order = orderOpt.get();
        OrderStatus current = order.getStatus();

        // Idempotency guard: only transition from PAYMENT_PENDING
        if (current != OrderStatus.PAYMENT_PENDING) {
            log.info("Order {} already in status {}, ignoring PAYMENT_COMPLETED event", orderId, current);
            return;
        }

        order.markPaymentCompleted();
        order.markConfirmed();
        orderRepository.save(order);
        log.info("Order {} confirmed after PAYMENT_COMPLETED event", orderId);
    }

    /**
     * Cancels the order on payment failure.
     * Idempotent: skipped if order is already in a terminal state (CANCELLED, FAILED, CONFIRMED, etc.).
     */
    private void handlePaymentFailed(Long orderId, JsonNode root) {
        Optional<Order> orderOpt = orderRepository.findById(orderId);
        if (orderOpt.isEmpty()) {
            log.warn("PAYMENT_FAILED received for unknown orderId={}, skipping", orderId);
            return;
        }

        Order order = orderOpt.get();
        OrderStatus current = order.getStatus();

        // Only cancel if still in a cancellable state (PENDING, INVENTORY_RESERVED, PAYMENT_PENDING)
        if (!order.canBeCancelled()) {
            log.info("Order {} in status {}, cannot cancel on PAYMENT_FAILED — skipping", orderId, current);
            return;
        }

        String reason = root.path("failureReason").asText("Payment failed");
        order.markCancelled(reason);
        orderRepository.save(order);
        log.info("Order {} cancelled due to PAYMENT_FAILED event (reason: {})", orderId, reason);
    }
}
