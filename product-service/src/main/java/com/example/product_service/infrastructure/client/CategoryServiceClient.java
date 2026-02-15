package com.example.product_service.infrastructure.client;

import com.example.product_service.infrastructure.client.dto.CategoryClientDTO;

import java.util.Optional;

/**
 * Client interface for category-service communication.
 */
public interface CategoryServiceClient {

    /**
     * Get category by ID.
     * @return Optional.empty() if not found or service unavailable
     */
    Optional<CategoryClientDTO> getById(Long id, String authToken);

    /**
     * Check if category exists and is active.
     */
    boolean existsAndActive(Long id, String authToken);
}
