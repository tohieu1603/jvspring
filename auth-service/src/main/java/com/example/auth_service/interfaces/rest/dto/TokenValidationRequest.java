package com.example.auth_service.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Request body for POST /api/auth/validate-token.
 * Inter-service validation calls send the raw JWT here.
 */
@Getter
@NoArgsConstructor
public class TokenValidationRequest {

    @NotBlank(message = "token must not be blank")
    private String token;
}
