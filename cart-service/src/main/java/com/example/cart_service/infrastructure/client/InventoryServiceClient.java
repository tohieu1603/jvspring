package com.example.cart_service.infrastructure.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Lightweight client for the inventory service.
 *
 * All methods degrade gracefully: when the inventory service is unreachable,
 * callers receive null instead of an exception so the cart flow is never
 * blocked by an optional downstream service.
 */
@Component
@Slf4j
public class InventoryServiceClient {

    private final RestTemplate restTemplate;
    private final String inventoryServiceUrl;

    public InventoryServiceClient(
            RestTemplate restTemplate,
            @Value("${services.inventory-url:http://inventory-service:8080}") String inventoryServiceUrl) {
        this.restTemplate = restTemplate;
        this.inventoryServiceUrl = inventoryServiceUrl;
    }

    /**
     * Returns true when the product has stock > 0.
     * Returns false when stock is confirmed zero.
     * Returns null when the inventory service is unavailable — callers should treat
     * null as "unknown: allow but warn" rather than blocking the cart operation.
     */
    public Boolean hasStock(Long productId) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/" + productId + "/available";
            log.debug("Checking inventory for product {} at: {}", productId, url);
            Boolean available = restTemplate.getForObject(url, Boolean.class);
            return available != null && available;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                // Product not tracked in inventory — treat as in-stock to avoid blocking
                log.warn("Product {} not found in inventory service; assuming in-stock", productId);
                return true;
            }
            log.warn("Inventory service returned error for product {}: {}", productId, e.getMessage());
            return null; // unknown — caller degrades gracefully
        } catch (RestClientException e) {
            log.warn("Inventory service unavailable for product {}: {}", productId, e.getMessage());
            return null; // unknown — caller degrades gracefully
        }
    }
}
