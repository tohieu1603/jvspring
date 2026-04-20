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
                // Catalog returns {"success":true,"data":{...}} wrapper
                @SuppressWarnings("unchecked")
                Map<String, Object> data = response.containsKey("data")
                    ? (Map<String, Object>) response.get("data") : response;

                // Catalog ProductDTO có priceRange.min (giá thấp nhất trong các variants).
                // Ưu tiên basePrice/price nếu có, fallback sang priceRange.min.
                BigDecimal price = BigDecimal.ZERO;
                if (data.get("basePrice") != null) {
                    price = new BigDecimal(data.get("basePrice").toString());
                } else if (data.get("price") != null) {
                    price = new BigDecimal(data.get("price").toString());
                } else if (data.get("priceRange") instanceof Map<?, ?> priceRange) {
                    Object min = priceRange.get("min");
                    if (min != null) price = new BigDecimal(min.toString());
                }

                return Optional.of(new ProductResponse(
                        data.get("id") != null ? ((Number) data.get("id")).longValue() : productId,
                        (String) data.get("name"),
                        price,
                        data.get("status") != null ? "ACTIVE".equals(data.get("status").toString()) : true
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
