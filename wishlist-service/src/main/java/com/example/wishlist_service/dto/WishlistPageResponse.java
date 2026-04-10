package com.example.wishlist_service.dto;

import java.util.List;

import com.microservices.common.dto.PageResponse;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Extends the standard PageResponse with an optional warnings list.
 * Warnings are populated when catalog-service indicates that some wishlist
 * items reference products that are no longer active or available.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistPageResponse {

    /** Paginated wishlist items (inactive products already filtered out when catalog is available). */
    private PageResponse<WishlistItemDTO> page;

    /**
     * Human-readable warnings about items that were removed from the result
     * because the product is inactive or deleted in catalog-service.
     * Empty list means no items were filtered.
     */
    private List<String> warnings;
}
