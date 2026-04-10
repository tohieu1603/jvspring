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

            // Convert List<ReservationItem> to Map<Long, Integer> (inventory expects productId→qty map)
            java.util.HashMap<Long, Integer> itemsMap = new java.util.HashMap<>();
            for (var item : items) {
                itemsMap.merge(item.productId(), item.quantity(), Integer::sum);
            }
            Map<String, Object> request = Map.of(
                    "orderId", String.valueOf(orderId),
                    "items", itemsMap
            );

            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = response.getBody();
                // Response: {"success":true,"data":{"reservationId":"..."}}
                Object data = body.get("data");
                if (data instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> dataMap = (Map<String, Object>) data;
                    // Inventory returns "orderId" as the reservation key
                    Object rid = dataMap.get("reservationId");
                    if (rid != null) return String.valueOf(rid);
                    Object oid = dataMap.get("orderId");
                    if (oid != null) return String.valueOf(oid);
                    return String.valueOf(orderId);
                }
                return String.valueOf(orderId);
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
     * Inventory expects: POST /api/inventory/confirm?orderId=xxx + body Map<Long, Integer>
     */
    public void confirmReservation(String reservationId) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/confirm?orderId=" + reservationId;
            log.info("Confirming reservation: {}", reservationId);

            // Send empty items map - inventory resolves from stored reservation
            restTemplate.postForEntity(url, new java.util.HashMap<Long, Integer>(), Void.class);
        } catch (RestClientException e) {
            log.error("Failed to confirm reservation {}: {}", reservationId, e.getMessage());
            throw new ServiceUnavailableException("Inventory service");
        }
    }

    /**
     * Release reserved stock (compensation in saga).
     * Inventory expects: POST /api/inventory/release?orderId=xxx + body Map<Long, Integer>
     */
    public void releaseReservation(String reservationId) {
        try {
            String url = inventoryServiceUrl + "/api/inventory/release?orderId=" + reservationId;
            log.info("Releasing reservation: {}", reservationId);

            restTemplate.postForEntity(url, new java.util.HashMap<Long, Integer>(), Void.class);
        } catch (RestClientException e) {
            log.error("Failed to release reservation {}: {}", reservationId, e.getMessage());
        }
    }

    public record ReservationItem(Long productId, Integer quantity) {}
}
