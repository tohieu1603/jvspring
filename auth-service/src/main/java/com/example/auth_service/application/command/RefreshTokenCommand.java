package com.example.auth_service.application.command;

import com.example.auth_service.application.common.Command;
import com.example.auth_service.application.dto.AuthResponseDTO;

/**
 * Command for refreshing access token
 */
public class RefreshTokenCommand implements Command<AuthResponseDTO> {

    private final String refreshToken;

    public RefreshTokenCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }
}
