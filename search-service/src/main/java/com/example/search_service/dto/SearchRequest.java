package com.example.search_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchRequest {

    private String query;       // full-text search term (nullable = list all)

    private String categoryId;  // optional filter

    private String brand;       // optional filter

    private Double minPrice;    // optional filter

    private Double maxPrice;    // optional filter

    @Builder.Default
    private String status = "ACTIVE";

    @Builder.Default
    @Min(value = 0, message = "Page must be >= 0")
    private int page = 0;

    @Builder.Default
    @Min(value = 1, message = "Size must be >= 1")
    @Max(value = 100, message = "Size must be <= 100")
    private int size = 20;

    /**
     * Sort options: "relevance" (default), "price_asc", "price_desc", "newest"
     */
    @Builder.Default
    private String sortBy = "relevance";
}
