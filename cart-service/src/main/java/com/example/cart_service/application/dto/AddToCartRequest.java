package com.example.cart_service.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddToCartRequest {

    @NotNull(message = "Variant ID is required")
    private Long variantId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 999, message = "Quantity must not exceed 999")
    private Integer quantity;

    /**
     * Optional idempotency key supplied by clients to prevent duplicate cart additions
     * on retries. When provided, the service returns the current cart state without
     * re-applying the operation if the key was already processed.
     */
    private String idempotencyKey;
}
