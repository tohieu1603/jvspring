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
 * Consumes payment events and sends notifications to users.
 * PAYMENT_COMPLETED → payment confirmation notification
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final NotificationApplicationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment-events", groupId = "notification-service-group")
    public void handlePaymentEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            if ("PAYMENT_COMPLETED".equals(eventType)) {
                handlePaymentCompleted(node);
            } else {
                log.debug("Ignored payment event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process payment event: {}", e.getMessage(), e);
        }
    }

    private void handlePaymentCompleted(JsonNode node) {
        Long userId = node.path("userId").asLong();
        String orderId = node.path("orderId").asText();
        String amount = node.path("amount").asText();
        String currency = node.path("currency").asText();
        String transactionId = node.path("transactionId").asText();
        Long paymentId = node.path("paymentId").asLong();

        SendNotificationRequest req = SendNotificationRequest.builder()
                .userId(userId)
                .type(NotificationType.IN_APP)
                .channel("in-app")
                .title("Payment Confirmed")
                .content(String.format(
                        "Your payment of %s %s for order #%s has been processed. Transaction ID: %s",
                        amount, currency, orderId, transactionId))
                .referenceType("PAYMENT")
                .referenceId(paymentId.toString())
                .build();

        notificationService.send(req);
        log.info("Sent PAYMENT_COMPLETED notification to userId={} for paymentId={}", userId, paymentId);
    }
}
