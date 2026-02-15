package com.example.auth_service.application.dto;

import lombok.Builder;
import lombok.Data;

/**
 * DTO for authentication response
 */
@Data
@Builder
public class AuthResponseDTO {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private Long userId;
    private String username;
    private String email;
}
