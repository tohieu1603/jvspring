package com.example.wishlist_service.client;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import lombok.extern.slf4j.Slf4j;

/**
 * HTTP client for catalog-service product lookups.
 * Fails gracefully: unavailable catalog returns empty/fallback rather than propagating errors.
 */
@Component
@Slf4j
public class ProductServiceClient {

    private final RestTemplate restTemplate;

    /** Base URL of catalog-service, e.g. http://localhost:8081 */
    @Value("${services.catalog.url}")
    private String catalogServiceUrl;

    public ProductServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Fetches a single product by ID from catalog-service.
     *
     * @return ProductInfo if found and active; empty if not found or service unavailable
     */
    public ProductInfo getProduct(String productId) {
        String url = catalogServiceUrl + "/api/products/" + productId;
        try {
            ResponseEntity<ProductInfo> response = restTemplate.getForEntity(url, ProductInfo.class);
            return response.getBody();
        } catch (HttpClientErrorException.NotFound ex) {
            // Product does not exist in catalog
            log.debug("Product {} not found in catalog-service", productId);
            return null;
        } catch (ResourceAccessException ex) {
            // Network / catalog-service is down — allow graceful degradation
            log.warn("catalog-service unavailable when fetching product {}: {}", productId, ex.getMessage());
            return null;
        } catch (Exception ex) {
            log.warn("Unexpected error fetching product {} from catalog-service: {}", productId, ex.getMessage());
            return null;
        }
    }

    /**
     * Batch-validates a list of productIds.
     * Returns the subset that are still active according to catalog-service.
     * If catalog-service is unavailable, returns all provided IDs unchanged (graceful degradation).
     *
     * @param productIds IDs to validate
     * @return list of ProductInfo for products that are active; if catalog unreachable returns null
     *         (caller interprets null as "service unavailable, skip filtering")
     */
    public List<ProductInfo> getActiveProducts(Collection<String> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<ProductInfo> activeProducts = new ArrayList<>();
        boolean catalogAvailable = true;

        for (String productId : productIds) {
            String url = catalogServiceUrl + "/api/products/" + productId;
            try {
                ResponseEntity<ProductInfo> response = restTemplate.getForEntity(url, ProductInfo.class);
                ProductInfo info = response.getBody();
                if (info != null && Boolean.TRUE.equals(info.getActive())) {
                    activeProducts.add(info);
                }
            } catch (HttpClientErrorException.NotFound ex) {
                // Product removed from catalog — intentionally excluded from results
                log.debug("Product {} no longer exists in catalog, will be filtered from wishlist", productId);
            } catch (ResourceAccessException ex) {
                // Catalog unreachable — signal caller to skip filtering entirely
                log.warn("catalog-service unavailable during batch product validation: {}", ex.getMessage());
                catalogAvailable = false;
                break;
            } catch (Exception ex) {
                log.warn("Error fetching product {} during batch validation: {}", productId, ex.getMessage());
                catalogAvailable = false;
                break;
            }
        }

        // Return null to signal catalog is unreachable so caller can degrade gracefully
        return catalogAvailable ? activeProducts : null;
    }

    /**
     * DTO representing the subset of product data needed by wishlist operations.
     * Mapped from catalog-service GET /api/products/{productId} response body.
     */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ProductInfo {
        private String id;
        private String name;
        private BigDecimal price;
        private String imageUrl;
        /** Whether the product is currently active/available for purchase */
        private Boolean active;
    }
}
