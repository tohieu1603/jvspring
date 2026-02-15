package com.example.cart_service.infrastructure.client;

import com.example.cart_service.application.dto.ProductDTO;
import com.example.cart_service.exception.ProductNotFoundException;
import com.example.cart_service.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class ProductServiceClient {

    private final RestTemplate restTemplate;
    private final String productServiceUrl;

    public ProductServiceClient(
            RestTemplate restTemplate,
            @Value("${services.product-url}") String productServiceUrl) {
        this.restTemplate = restTemplate;
        this.productServiceUrl = productServiceUrl;
    }

    public ProductDTO getProduct(Long productId) {
        try {
            String url = productServiceUrl + "/api/products/" + productId;
            log.debug("Fetching product from: {}", url);

            ProductDTO product = restTemplate.getForObject(url, ProductDTO.class);
            if (product == null) {
                throw new ProductNotFoundException(productId);
            }
            return product;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ProductNotFoundException(productId);
            }
            log.error("Error fetching product {}: {}", productId, e.getMessage());
            throw new ServiceUnavailableException("Product service error: " + e.getMessage());
        } catch (RestClientException e) {
            log.error("Product service unavailable: {}", e.getMessage());
            throw new ServiceUnavailableException("Product service is unavailable");
        }
    }

    public boolean isProductAvailable(Long productId) {
        try {
            ProductDTO product = getProduct(productId);
            return product.getActive() != null && product.getActive();
        } catch (ProductNotFoundException e) {
            return false;
        }
    }
}
