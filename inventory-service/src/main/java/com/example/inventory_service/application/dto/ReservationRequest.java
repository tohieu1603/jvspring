package com.example.inventory_service.application.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.*;

/**
 * Request DTO for reserving stock.
 * All fields are validated before the service layer processes them.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationRequest {

    /** Unique order identifier - must not be blank. */
    @NotBlank(message = "orderId must not be blank")
    private String orderId;

    /**
     * Map of productId -> quantity to reserve.
     * Must not be empty; all quantity values must be positive (>= 1).
     * Note: @Positive on map values is enforced manually in the service layer
     * since Jakarta Validation does not cascade into map values by default.
     */
    @NotEmpty(message = "items must not be empty")
    private Map<Long, @Positive(message = "quantity must be positive") Integer> items;
}
