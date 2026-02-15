package com.example.order_service.infrastructure.client;

import com.example.order_service.exception.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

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

    public Optional<ProductResponse> getProduct(Long productId) {
        try {
            String url = productServiceUrl + "/api/products/" + productId;
            log.debug("Fetching product: {}", productId);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response != null) {
                return Optional.of(new ProductResponse(
                        ((Number) response.get("id")).longValue(),
                        (String) response.get("name"),
                        new BigDecimal(response.get("price").toString()),
                        (Boolean) response.get("active")
                ));
            }
            return Optional.empty();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return Optional.empty();
            }
            log.error("Error fetching product {}: {}", productId, e.getMessage());
            throw new ServiceUnavailableException("Product service");
        } catch (RestClientException e) {
            log.error("Product service unavailable: {}", e.getMessage());
            throw new ServiceUnavailableException("Product service");
        }
    }

    public record ProductResponse(
            Long id,
            String name,
            BigDecimal price,
            Boolean active) {}
}
