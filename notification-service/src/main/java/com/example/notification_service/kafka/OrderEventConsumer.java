package com.example.notification_service.kafka;

import com.example.notification_service.dto.SendNotificationRequest;
import com.example.notification_service.service.NotificationApplicationService;
import com.example.notification_service.entity.NotificationType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes order events and sends notifications to users.
 * ORDER_PLACED → order confirmation in-app notification
 * ORDER_CANCELLED → cancellation notification
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final NotificationApplicationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "notification-service-group")
    public void handleOrderEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            switch (eventType) {
                case "ORDER_PLACED" -> handleOrderPlaced(node);
                case "ORDER_CANCELLED" -> handleOrderCancelled(node);
                default -> log.debug("Ignored order event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process order event: {}", e.getMessage(), e);
        }
    }

    private void handleOrderPlaced(JsonNode node) {
        Long userId = node.path("userId").asLong();
        Long orderId = node.path("orderId").asLong();
        String totalAmount = node.path("totalAmount").asText();

        SendNotificationRequest req = SendNotificationRequest.builder()
                .userId(userId)
                .type(NotificationType.IN_APP)
                .channel("in-app")
                .title("Order Confirmed")
                .content(String.format("Your order #%d has been placed successfully. Total: %s", orderId, totalAmount))
                .referenceType("ORDER")
                .referenceId(orderId.toString())
                .build();

        notificationService.send(req);
        log.info("Sent ORDER_PLACED notification to userId={} for orderId={}", userId, orderId);
    }

    private void handleOrderCancelled(JsonNode node) {
        Long userId = node.path("userId").asLong();
        Long orderId = node.path("orderId").asLong();

        SendNotificationRequest req = SendNotificationRequest.builder()
                .userId(userId)
                .type(NotificationType.IN_APP)
                .channel("in-app")
                .title("Order Cancelled")
                .content(String.format("Your order #%d has been cancelled.", orderId))
                .referenceType("ORDER")
                .referenceId(orderId.toString())
                .build();

        notificationService.send(req);
        log.info("Sent ORDER_CANCELLED notification to userId={} for orderId={}", userId, orderId);
    }
}
