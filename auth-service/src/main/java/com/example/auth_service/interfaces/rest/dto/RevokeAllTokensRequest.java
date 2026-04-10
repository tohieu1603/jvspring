package com.example.auth_service.interfaces.rest.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request body for POST /api/auth/revoke-all.
 */
@Getter
@NoArgsConstructor
public class RevokeAllTokensRequest {

    @NotNull(message = "userId must not be null")
    private Long userId;

    /** Reason for revocation (defaults to ADMIN_REVOKE when omitted). */
    private String reason = "ADMIN_REVOKE";
}
