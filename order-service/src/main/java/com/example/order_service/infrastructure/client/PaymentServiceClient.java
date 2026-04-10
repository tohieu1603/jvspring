package com.example.order_service.infrastructure.client;

import com.example.order_service.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Client to call payment-service REST API from order-service.
 */
@Component
@Slf4j
public class PaymentServiceClient {

    private final RestTemplate restTemplate;
    private final String paymentServiceUrl;

    public PaymentServiceClient(
            RestTemplate restTemplate,
            @Value("${services.payment-url}") String paymentServiceUrl) {
        this.restTemplate = restTemplate;
        this.paymentServiceUrl = paymentServiceUrl;
    }

    /**
     * Process refund for the payment tied to the given order.
     * Resolves paymentId by orderId first, then calls process-refund (admin endpoint).
     */
    public void processRefundForOrder(Long orderId, BigDecimal refundAmount, String adminToken) {
        try {
            HttpHeaders headers = buildAdminHeaders(adminToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            // Step 1: resolve payment by orderId
            String lookupUrl = paymentServiceUrl + "/api/payments/order/" + orderId;
            ResponseEntity<Map<String, Object>> lookupResp = restTemplate.exchange(
                    lookupUrl, HttpMethod.GET, entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {});

            Map<String, Object> body = lookupResp.getBody();
            if (lookupResp.getStatusCode() != HttpStatus.OK || body == null) {
                log.warn("No payment found for orderId={}, skipping refund", orderId);
                return;
            }

            // Unwrap ApiResponse: { success: true, data: { id: ... } }
            Object dataObj = body.get("data");
            if (!(dataObj instanceof Map<?, ?> data)) {
                log.warn("Unexpected payment lookup response for orderId={}", orderId);
                return;
            }
            Number paymentId = (Number) data.get("id");
            if (paymentId == null) {
                log.warn("Payment id null for orderId={}", orderId);
                return;
            }

            // Step 2: process-refund (admin endpoint)
            String refundUrl = paymentServiceUrl + "/api/payments/" + paymentId.longValue() + "/process-refund";
            restTemplate.exchange(refundUrl, HttpMethod.POST, new HttpEntity<>(headers),
                    new ParameterizedTypeReference<Map<String, Object>>() {});
            log.info("Processed refund for orderId={} paymentId={}", orderId, paymentId.longValue());

        } catch (RestClientException e) {
            log.error("Failed to process refund for orderId={}: {}", orderId, e.getMessage());
            throw new ServiceUnavailableException("Payment service");
        }
    }

    private HttpHeaders buildAdminHeaders(String adminToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (adminToken != null) {
            headers.set("Authorization", "Bearer " + adminToken);
        }
        return headers;
    }
}
