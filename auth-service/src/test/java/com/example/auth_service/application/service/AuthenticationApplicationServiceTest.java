package com.example.auth_service.application.service;

import com.example.auth_service.application.command.*;
import com.example.auth_service.application.dto.AuthResponseDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthenticationApplicationService.
 *
 * The service is a thin facade that delegates to command handlers.
 * Tests verify that:
 * - Each method delegates to the correct handler
 * - Results are returned as-is from the handler
 * - Exceptions from handlers propagate to the caller
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationApplicationServiceTest {

    @Mock
    private RegisterUserCommandHandler registerHandler;

    @Mock
    private LoginCommandHandler loginHandler;

    @Mock
    private RefreshTokenCommandHandler refreshHandler;

    @Mock
    private LogoutCommandHandler logoutHandler;

    @InjectMocks
    private AuthenticationApplicationService service;

    private AuthResponseDTO sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = AuthResponseDTO.builder()
                .accessToken("access.token.value")
                .refreshToken("refresh-token-uuid")
                .tokenType("Bearer")
                .expiresIn(3600L)
                .userId(1L)
                .username("testuser")
                .email("test@example.com")
                .build();
    }

    // -------------------------------------------------------------------------
    // register()
    // -------------------------------------------------------------------------

    @Test
    void testRegisterSuccess() {
        RegisterUserCommand command = new RegisterUserCommand(
                "testuser", "test@example.com", "Password1!", "Test", "User");
        when(registerHandler.handle(command)).thenReturn(sampleResponse);

        AuthResponseDTO result = service.register(command);

        assertThat(result).isEqualTo(sampleResponse);
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getAccessToken()).isEqualTo("access.token.value");
        verify(registerHandler, times(1)).handle(command);
    }

    @Test
    void testRegisterDuplicateUsername() {
        RegisterUserCommand command = new RegisterUserCommand(
                "existinguser", "other@example.com", "Password1!", "Other", "User");
        when(registerHandler.handle(command))
                .thenThrow(new IllegalArgumentException("Username already exists"));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> service.register(command));

        assertThat(ex.getMessage()).contains("Username already exists");
        verify(registerHandler, times(1)).handle(command);
    }

    // -------------------------------------------------------------------------
    // login()
    // -------------------------------------------------------------------------

    @Test
    void testLoginSuccess() {
        LoginCommand command = new LoginCommand("testuser", "Password1!");
        when(loginHandler.handle(command)).thenReturn(sampleResponse);

        AuthResponseDTO result = service.login(command);

        assertThat(result).isEqualTo(sampleResponse);
        assertThat(result.getTokenType()).isEqualTo("Bearer");
        verify(loginHandler, times(1)).handle(command);
    }

    @Test
    void testLoginWrongPassword() {
        LoginCommand command = new LoginCommand("testuser", "wrongpassword");
        when(loginHandler.handle(command))
                .thenThrow(new IllegalArgumentException("Invalid username or password"));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> service.login(command));

        assertThat(ex.getMessage()).contains("Invalid username or password");
        verify(loginHandler, times(1)).handle(command);
    }

    // -------------------------------------------------------------------------
    // validateToken() — represented by the underlying JwtTokenProvider which
    // is tested via the login / register responses carrying a valid token.
    // The service itself does not expose a validateToken method; we verify the
    // access token field is populated when login succeeds.
    // -------------------------------------------------------------------------

    @Test
    void testValidateToken() {
        // AuthenticationApplicationService does not directly validate tokens —
        // that responsibility lives in JwtTokenProvider (infrastructure).
        // This test verifies that a successful login returns a non-blank access token
        // that can subsequently be validated.
        LoginCommand command = new LoginCommand("testuser", "Password1!");
        when(loginHandler.handle(command)).thenReturn(sampleResponse);

        AuthResponseDTO result = service.login(command);

        assertThat(result.getAccessToken()).isNotBlank();
        assertThat(result.getExpiresIn()).isPositive();
    }

    // -------------------------------------------------------------------------
    // refreshToken()
    // -------------------------------------------------------------------------

    @Test
    void testRefreshToken() {
        RefreshTokenCommand command = new RefreshTokenCommand("refresh-token-uuid");
        AuthResponseDTO newResponse = AuthResponseDTO.builder()
                .accessToken("new.access.token")
                .refreshToken("new-refresh-uuid")
                .tokenType("Bearer")
                .expiresIn(3600L)
                .userId(1L)
                .username("testuser")
                .email("test@example.com")
                .build();
        when(refreshHandler.handle(command)).thenReturn(newResponse);

        AuthResponseDTO result = service.refreshToken(command);

        assertThat(result.getAccessToken()).isEqualTo("new.access.token");
        assertThat(result.getRefreshToken()).isEqualTo("new-refresh-uuid");
        verify(refreshHandler, times(1)).handle(command);
    }

    @Test
    void testRefreshTokenInvalidToken() {
        RefreshTokenCommand command = new RefreshTokenCommand("invalid-token");
        when(refreshHandler.handle(command))
                .thenThrow(new IllegalArgumentException("Invalid refresh token"));

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class, () -> service.refreshToken(command));

        assertThat(ex.getMessage()).contains("Invalid refresh token");
        verify(refreshHandler, times(1)).handle(command);
    }

    // -------------------------------------------------------------------------
    // logout()
    // -------------------------------------------------------------------------

    @Test
    void testLogoutDelegatesAndReturnsVoid() {
        LogoutCommand command = new LogoutCommand("refresh-token-uuid");
        doNothing().when(logoutHandler).handle(command);

        service.logout(command);

        verify(logoutHandler, times(1)).handle(command);
    }
}
