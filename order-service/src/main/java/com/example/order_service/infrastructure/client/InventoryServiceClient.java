package com.example.order_service.infrastructure.client;

import com.example.order_service.exception.InsufficientStockException;
import com.example.order_service.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class InventoryServiceClient {

    private final RestTemplate restTemplate;
    private final String inventoryServiceUrl;

    public InventoryServiceClient(
            RestTemplate restTemplate,
            @Value("${services.inventory-url}") String inventoryServiceUrl) {
        this.restTemplate = restTemplate;
        this.inventoryServiceUrl = inventoryServiceUrl;
    }

    /**
     * Reserve inventory for order items.
     * Returns reservation ID for later confirmation/release.
     */
    public String reserveStock(Long orderId, List<ReservationItem> items) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/reserve";
            log.info("Reserving stock for order {}: {}", orderId, items);

            Map<String, Object> request = Map.of(
                    "orderId", orderId,
                    "items", items
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return (String) response.getBody().get("reservationId");
            }
            throw new ServiceUnavailableException("Inventory service");
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                // Insufficient stock
                log.warn("Insufficient stock for order {}", orderId);
                throw new InsufficientStockException(0L); // Generic
            }
            log.error("Error reserving stock: {}", e.getMessage());
            throw new ServiceUnavailableException("Inventory service");
        } catch (RestClientException e) {
            log.error("Inventory service unavailable: {}", e.getMessage());
            throw new ServiceUnavailableException("Inventory service");
        }
    }

    /**
     * Confirm reserved stock after successful payment.
     */
    public void confirmReservation(String reservationId) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/confirm/" + reservationId;
            log.info("Confirming reservation: {}", reservationId);

            restTemplate.postForEntity(url, null, Void.class);
        } catch (RestClientException e) {
            log.error("Failed to confirm reservation {}: {}", reservationId, e.getMessage());
            // This is a critical error - needs manual intervention or retry
            throw new ServiceUnavailableException("Inventory service");
        }
    }

    /**
     * Release reserved stock (compensation in saga).
     */
    public void releaseReservation(String reservationId) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/release/" + reservationId;
            log.info("Releasing reservation: {}", reservationId);

            restTemplate.postForEntity(url, null, Void.class);
        } catch (RestClientException e) {
            log.error("Failed to release reservation {}: {}", reservationId, e.getMessage());
            // Log for manual cleanup - don't fail the compensation
        }
    }

    public record ReservationItem(Long productId, Integer quantity) {}
}
