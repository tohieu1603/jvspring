package com.example.order_service.infrastructure.client;

import com.example.order_service.exception.EmptyCartException;
import com.example.order_service.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class CartServiceClient {

    private final RestTemplate restTemplate;
    private final String cartServiceUrl;

    public CartServiceClient(
            RestTemplate restTemplate,
            @Value("${services.cart-url}") String cartServiceUrl) {
        this.restTemplate = restTemplate;
        this.cartServiceUrl = cartServiceUrl;
    }

    /**
     * Get cart items for a user.
     */
    @SuppressWarnings("unchecked")
    public List<CartItemResponse> getCart(Long userId, String authToken) {
        try {
            String url = cartServiceUrl + "/api/cart";
            log.info("Fetching cart for user {}", userId);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + authToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List<Map<String, Object>> items =
                        (List<Map<String, Object>>) response.getBody().get("items");

                if (items == null || items.isEmpty()) {
                    throw new EmptyCartException();
                }

                return items.stream()
                        .map(item -> new CartItemResponse(
                                ((Number) item.get("productId")).longValue(),
                                (String) item.get("productName"),
                                new BigDecimal(item.get("unitPrice").toString()),
                                ((Number) item.get("quantity")).intValue()
                        ))
                        .toList();
            }
            return Collections.emptyList();
        } catch (EmptyCartException e) {
            throw e;
        } catch (RestClientException e) {
            log.error("Cart service unavailable: {}", e.getMessage());
            throw new ServiceUnavailableException("Cart service");
        }
    }

    /**
     * Clear user's cart after successful order.
     */
    public void clearCart(Long userId, String authToken) {
        try {
            String url = cartServiceUrl + "/api/cart";
            log.info("Clearing cart for user {}", userId);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + authToken);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            restTemplate.exchange(url, HttpMethod.DELETE, entity, Void.class);
        } catch (RestClientException e) {
            log.error("Failed to clear cart for user {}: {}", userId, e.getMessage());
            // Non-critical - cart can be cleared manually
        }
    }

    public record CartItemResponse(
            Long productId,
            String productName,
            BigDecimal unitPrice,
            Integer quantity) {}
}
