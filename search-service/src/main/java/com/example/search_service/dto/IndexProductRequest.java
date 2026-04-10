package com.example.search_service.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IndexProductRequest {

    @NotBlank(message = "Product ID is required")
    private String id;

    @NotBlank(message = "Product name is required")
    private String name;

    private String description;

    private String categoryId;

    private String categoryName;

    private String brand;

    @Builder.Default
    private String status = "ACTIVE";

    private Double minPrice;

    private Double maxPrice;

    private Integer totalStock;

    private List<String> tags;

    private Instant createdAt;

    private Instant updatedAt;
}
