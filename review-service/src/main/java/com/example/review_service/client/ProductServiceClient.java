package com.example.review_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.example.review_service.exception.ServiceUnavailableException;

import lombok.extern.slf4j.Slf4j;

/**
 * Client for communicating with catalog-service to verify product existence.
 * Falls back gracefully when the catalog-service is unavailable.
 */
@Component
@Slf4j
public class ProductServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.catalog-service.url:http://localhost:8082}")
    private String catalogServiceUrl;

    public ProductServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Checks whether the product exists and is active in the catalog.
     *
     * @param productId the product ID to verify
     * @return true if the product exists and is active; false if definitively not found
     * @throws ServiceUnavailableException if catalog-service cannot be reached
     */
    public boolean isProductActiveAndExists(String productId) {
        String url = catalogServiceUrl + "/api/products/{productId}";
        try {
            // A successful 2xx response means the product exists; we trust the catalog
            // to only return active products via this endpoint
            restTemplate.getForObject(url, Object.class, productId);
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            // 404 is a definitive "product does not exist or is inactive"
            return false;
        } catch (RestClientException e) {
            log.warn("Catalog service unavailable when checking productId={}: {}",
                    productId, e.getMessage());
            throw new ServiceUnavailableException("catalog-service");
        }
    }
}
