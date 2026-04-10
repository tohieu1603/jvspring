package com.example.search_service.kafka;

import com.example.search_service.dto.IndexProductRequest;
import com.example.search_service.service.SearchApplicationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumes catalog events and keeps the search index in sync.
 * PRODUCT_CREATED / PRODUCT_UPDATED → index product
 * PRODUCT_DELETED → remove product from index
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventConsumer {

    private final SearchApplicationService searchApplicationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "catalog-events", groupId = "search-service-group")
    public void handleCatalogEvent(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            String eventType = node.path("eventType").asText();

            switch (eventType) {
                case "PRODUCT_CREATED", "PRODUCT_UPDATED" -> indexProduct(node, eventType);
                case "PRODUCT_DELETED" -> removeProduct(node);
                default -> log.debug("Ignored catalog event type: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Failed to process catalog event for search index: {}", e.getMessage(), e);
        }
    }

    private void indexProduct(JsonNode node, String eventType) {
        Long productId = node.path("productId").asLong();
        String name = node.path("name").asText();
        String slug = node.path("slug").asText();
        Long categoryId = node.path("categoryId").asLong();

        IndexProductRequest req = IndexProductRequest.builder()
                .id(productId.toString())
                .name(name)
                .categoryId(categoryId > 0 ? categoryId.toString() : null)
                .status("ACTIVE")
                .build();

        searchApplicationService.indexProduct(req);
        log.info("Indexed product from {} event: productId={} name={}", eventType, productId, name);
    }

    private void removeProduct(JsonNode node) {
        Long productId = node.path("productId").asLong();
        searchApplicationService.removeProduct(productId.toString());
        log.info("Removed product from search index: productId={}", productId);
    }
}
