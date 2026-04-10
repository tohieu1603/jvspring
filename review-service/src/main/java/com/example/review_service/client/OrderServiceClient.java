package com.example.review_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.example.review_service.exception.ServiceUnavailableException;

import lombok.extern.slf4j.Slf4j;

/**
 * Client for communicating with the order-service to verify purchase history.
 * Falls back gracefully when the order-service is unavailable.
 */
@Component
@Slf4j
public class OrderServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.order-service.url:http://localhost:8081}")
    private String orderServiceUrl;

    public OrderServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Checks whether the given user has a completed order for the given product.
     *
     * @param userId    the authenticated user's ID
     * @param productId the product being reviewed
     * @return true if at least one order exists; false if definitively not found
     * @throws ServiceUnavailableException if the order-service cannot be reached
     *         (callers should decide whether to allow or block the review)
     */
    public boolean hasUserPurchasedProduct(Long userId, String productId) {
        String url = orderServiceUrl + "/api/orders/exists?userId={userId}&productId={productId}";
        try {
            Boolean result = restTemplate.getForObject(url, Boolean.class, userId, productId);
            // Treat a null response the same as "not found" — conservative fallback
            return Boolean.TRUE.equals(result);
        } catch (HttpClientErrorException.NotFound e) {
            // 404 is a definitive "no order found"
            return false;
        } catch (RestClientException e) {
            log.warn("Order service unavailable when checking purchase for userId={} productId={}: {}",
                    userId, productId, e.getMessage());
            throw new ServiceUnavailableException("order-service");
        }
    }
}
