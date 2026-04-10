package com.example.recommendation_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * Request body for manually recording a user activity (used for testing / client-side tracking).
 */
@Data
public class RecordActivityRequest {

    @NotNull
    private Long userId;

    @NotBlank
    @Pattern(regexp = "VIEW|PURCHASE|CART_ADD|WISHLIST",
             message = "activityType must be VIEW, PURCHASE, CART_ADD, or WISHLIST")
    private String activityType;

    @NotNull
    private Long productId;

    @NotBlank
    private String productName;

    private String categoryName;
}
