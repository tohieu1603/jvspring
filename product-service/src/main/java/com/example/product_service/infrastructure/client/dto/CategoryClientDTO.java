package com.example.product_service.infrastructure.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for Category data received from category-service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryClientDTO {
    private Long id;
    private String name;
    private String slug;
    private Long parentId;
    private boolean active;
}
