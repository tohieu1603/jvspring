package com.example.analytics_service.kafka;

import com.example.analytics_service.service.AnalyticsApplicationService;
import com.example.analytics_service.dto.TrackEventRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Streams order and payment events into analytics for tracking.
 * ORDER_PLACED → records event with referenceType=ORDER
 * PAYMENT_COMPLETED → records event with referenceType=PAYMENT
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EventStreamConsumer {

    private final AnalyticsApplicationService analyticsService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "analytics-service-group")
    public void handleOrderEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            switch (eventType) {
                case "ORDER_PLACED" -> {
                    Long userId = node.path("userId").asLong();
                    Long orderId = node.path("orderId").asLong();
                    String totalAmount = node.path("totalAmount").asText();

                    TrackEventRequest req = TrackEventRequest.builder()
                            .eventType(eventType)
                            .userId(userId)
                            .referenceId(orderId.toString())
                            .referenceType("ORDER")
                            .metadata(String.format("{\"amount\":\"%s\"}", totalAmount))
                            .build();

                    analyticsService.trackEvent(req);
                    log.info("Recorded ORDER_PLACED event for userId={} orderId={}", userId, orderId);
                }
                case "ORDER_CANCELLED" -> {
                    Long userId = node.path("userId").asLong();
                    Long orderId = node.path("orderId").asLong();

                    TrackEventRequest req = TrackEventRequest.builder()
                            .eventType(eventType)
                            .userId(userId)
                            .referenceId(orderId.toString())
                            .referenceType("ORDER")
                            .build();

                    analyticsService.trackEvent(req);
                    log.info("Recorded ORDER_CANCELLED event for userId={} orderId={}", userId, orderId);
                }
                default -> log.debug("Ignored order event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process order event for analytics: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "analytics-service-group")
    public void handlePaymentEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            if ("PAYMENT_COMPLETED".equals(eventType)) {
                Long userId = node.path("userId").asLong();
                Long paymentId = node.path("paymentId").asLong();
                String amount = node.path("amount").asText();
                String currency = node.path("currency").asText();

                TrackEventRequest req = TrackEventRequest.builder()
                        .eventType(eventType)
                        .userId(userId)
                        .referenceId(paymentId.toString())
                        .referenceType("PAYMENT")
                        .metadata(String.format("{\"amount\":\"%s\",\"currency\":\"%s\"}", amount, currency))
                        .build();

                analyticsService.trackEvent(req);
                log.info("Recorded PAYMENT_COMPLETED event for userId={} paymentId={}", userId, paymentId);
            } else {
                log.debug("Ignored payment event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process payment event for analytics: {}", e.getMessage(), e);
        }
    }
}
