package com.example.order_service.infrastructure.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client to call voucher-service REST API from order-service.
 * Used for saga compensation: releases a voucher when an order is cancelled.
 */
@Component
@Slf4j
public class VoucherServiceClient {

    private final RestTemplate restTemplate;
    private final String voucherServiceUrl;

    public VoucherServiceClient(
            RestTemplate restTemplate,
            @Value("${services.voucher-url}") String voucherServiceUrl) {
        this.restTemplate = restTemplate;
        this.voucherServiceUrl = voucherServiceUrl;
    }

    /**
     * Releases a voucher usage record tied to the given order.
     * This is a best-effort call: failures are logged as warnings but never
     * propagate so they cannot block order cancellation.
     *
     * @param voucherCode the voucher code that was applied to the order
     * @param orderId     the order ID whose voucher usage should be released
     */
    public void releaseVoucher(String voucherCode, String orderId) {
        try {
            String url = voucherServiceUrl + "/api/vouchers/release";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // ReleaseVoucherRequest expects { "code": "...", "orderId": "..." }
            Map<String, String> body = Map.of("code", voucherCode, "orderId", orderId);
            HttpEntity<Map<String, String>> request = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(url, request, Void.class);
            log.info("Released voucher '{}' for order {}", voucherCode, orderId);

        } catch (RestClientException e) {
            // Non-blocking: log and continue — voucher release failure must not abort cancellation
            log.warn("Failed to release voucher '{}' for order {}: {}", voucherCode, orderId, e.getMessage());
        }
    }
}
