package com.example.auth_service.interfaces.rest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Response body for the POST /api/auth/validate-token endpoint.
 * Consumed by other microservices that need full revocation-aware validation.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenValidationResponse {

    /** True when the token passes all four validation layers. */
    private boolean valid;

    /** User ID extracted from the token (null when invalid). */
    private Long userId;

    /**
     * Human-readable explanation when valid=false.
     * Examples: SIGNATURE_INVALID, EXPIRED, BLACKLISTED, VERSION_MISMATCH
     */
    private String reason;
}
