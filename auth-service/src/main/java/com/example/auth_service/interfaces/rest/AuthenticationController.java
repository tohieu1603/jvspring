package com.example.auth_service.interfaces.rest;

import com.example.auth_service.application.command.*;
import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.application.dto.UserDTO;
import com.example.auth_service.application.service.AuthenticationApplicationService;
import com.example.auth_service.application.service.UserQueryApplicationService;
import com.example.auth_service.interfaces.rest.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Authentication
 * Clean design: delegates to Application Services
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication APIs")
public class AuthenticationController {

    private final AuthenticationApplicationService authService;
    private final UserQueryApplicationService userQueryService;

    public AuthenticationController(
        AuthenticationApplicationService authService,
        UserQueryApplicationService userQueryService
    ) {
        this.authService = authService;
        this.userQueryService = userQueryService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> register(
        @Valid @RequestBody RegisterRequest request
    ) {
        RegisterUserCommand command = new RegisterUserCommand(
            request.getUsername(),
            request.getEmail(),
            request.getPassword(),
            request.getFirstName(),
            request.getLastName()
        );

        AuthResponseDTO response = authService.register(command);

        return ResponseEntity.ok(ApiResponse.success(
            "User registered successfully",
            response
        ));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and get tokens")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> login(
        @Valid @RequestBody LoginRequest request
    ) {
        LoginCommand command = new LoginCommand(
            request.getUsername(),
            request.getPassword()
        );

        AuthResponseDTO response = authService.login(command);

        return ResponseEntity.ok(ApiResponse.success(
            "Login successful",
            response
        ));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> refreshToken(
        @Valid @RequestBody RefreshTokenRequest request
    ) {
        RefreshTokenCommand command = new RefreshTokenCommand(request.getRefreshToken());

        AuthResponseDTO response = authService.refreshToken(command);

        return ResponseEntity.ok(ApiResponse.success(
            "Token refreshed successfully",
            response
        ));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout user (revoke refresh token)")
    public ResponseEntity<ApiResponse<Void>> logout(
        @Valid @RequestBody RefreshTokenRequest request
    ) {
        LogoutCommand command = new LogoutCommand(request.getRefreshToken());

        authService.logout(command);

        return ResponseEntity.ok(ApiResponse.success(
            "Logout successful",
            null
        ));
    }

    @GetMapping("/validate")
    @Operation(summary = "Validate JWT token")
    public ResponseEntity<ApiResponse<Boolean>> validateToken(
        @RequestParam String token
    ) {
        boolean isValid = userQueryService.validateToken(token);

        return ResponseEntity.ok(ApiResponse.success(
            "Token validation result",
            isValid
        ));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER') or #userId == authentication.principal.userId")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(
        @PathVariable Long userId
    ) {
        UserDTO user = userQueryService.getUserById(userId);

        return ResponseEntity.ok(ApiResponse.success(
            "User retrieved successfully",
            user
        ));
    }

    @GetMapping("/user")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Get user by username")
    public ResponseEntity<ApiResponse<UserDTO>> getUserByUsername(
        @RequestParam String username
    ) {
        UserDTO user = userQueryService.getUserByUsername(username);

        return ResponseEntity.ok(ApiResponse.success(
            "User retrieved successfully",
            user
        ));
    }

    @GetMapping("/check-permission")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Check if user has permission")
    public ResponseEntity<ApiResponse<Boolean>> checkPermission(
        @RequestParam Long userId,
        @RequestParam String permission
    ) {
        boolean hasPermission = userQueryService.checkPermission(userId, permission);

        return ResponseEntity.ok(ApiResponse.success(
            hasPermission ? "User has permission" : "User does not have permission",
            hasPermission
        ));
    }

    @GetMapping("/check-role")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Check if user has role")
    public ResponseEntity<ApiResponse<Boolean>> checkRole(
        @RequestParam Long userId,
        @RequestParam String role
    ) {
        boolean hasRole = userQueryService.checkRole(userId, role);

        return ResponseEntity.ok(ApiResponse.success(
            hasRole ? "User has role" : "User does not have role",
            hasRole
        ));
    }
}
