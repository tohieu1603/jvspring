package com.example.auth_service.interfaces.rest;

import com.example.auth_service.application.command.*;
import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.application.dto.UserDTO;
import com.example.auth_service.application.service.AuthenticationApplicationService;
import com.example.auth_service.application.service.UserQueryApplicationService;
import com.example.auth_service.interfaces.rest.dto.*;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.CursorPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Authentication.
 * Clean design: delegates to Application Services.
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
        return ResponseEntity.ok(ApiResponse.success("User registered successfully",
            authService.register(command)));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and get tokens")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> login(
        @Valid @RequestBody LoginRequest request
    ) {
        LoginCommand command = new LoginCommand(request.getUsername(), request.getPassword());
        return ResponseEntity.ok(ApiResponse.success("Login successful",
            authService.login(command)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> refreshToken(
        @Valid @RequestBody RefreshTokenRequest request
    ) {
        RefreshTokenCommand command = new RefreshTokenCommand(request.getRefreshToken());
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully",
            authService.refreshToken(command)));
    }

    /**
     * Logout — revokes the refresh token in DB and immediately blacklists the
     * access token in Redis + DB so it cannot be reused for its remaining lifetime.
     * The access token is read from the Authorization header when present.
     */
    @PostMapping("/logout")
    @Operation(summary = "Logout user (revoke refresh token and blacklist access token)")
    public ResponseEntity<ApiResponse<Void>> logout(
        @Valid @RequestBody RefreshTokenRequest request,
        @RequestHeader(value = "Authorization", required = false) String authorizationHeader
    ) {
        // Extract raw JWT from "Bearer <token>" header if provided
        String accessToken = null;
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            accessToken = authorizationHeader.substring(7);
        }

        LogoutCommand command = new LogoutCommand(request.getRefreshToken(), accessToken);
        authService.logout(command);
        return ResponseEntity.ok(ApiResponse.success("Logout successful", null));
    }

    /**
     * Existing simple validate endpoint — checks signature + expiry only.
     * Kept for backward compatibility with existing callers.
     */
    @GetMapping("/validate")
    @Operation(summary = "Validate JWT token (signature + expiry only)")
    public ResponseEntity<ApiResponse<Boolean>> validateToken(
        @RequestParam String token
    ) {
        boolean isValid = userQueryService.validateToken(token);
        return ResponseEntity.ok(ApiResponse.success("Token validation result", isValid));
    }

    /**
     * Full 4-layer token validation for inter-service calls:
     *  1. Signature valid  2. Not expired  3. Not blacklisted  4. tokenVersion matches
     */
    @PostMapping("/validate-token")
    @Operation(summary = "Full revocation-aware token validation (for inter-service use)")
    public ResponseEntity<ApiResponse<TokenValidationResponse>> validateTokenFull(
        @Valid @RequestBody TokenValidationRequest request
    ) {
        TokenValidationResponse result = userQueryService.validateTokenFull(request.getToken());
        String message = result.isValid() ? "Token is valid" : "Token is invalid: " + result.getReason();
        return ResponseEntity.ok(ApiResponse.success(message, result));
    }

    /**
     * Revoke ALL active tokens for a user (nuclear option).
     * Restricted to ADMIN role or the user themselves.
     */
    @PostMapping("/revoke-all")
    @PreAuthorize("hasRole('ADMIN') or #request.userId == authentication.principal.userId")
    @Operation(summary = "Revoke all tokens for a user (admin or self)")
    public ResponseEntity<ApiResponse<Void>> revokeAllTokens(
        @Valid @RequestBody RevokeAllTokensRequest request
    ) {
        RevokeAllUserTokensCommand command = new RevokeAllUserTokensCommand(
            request.getUserId(),
            request.getReason()
        );
        authService.revokeAllUserTokens(command);
        return ResponseEntity.ok(ApiResponse.success(
            "All tokens revoked for user " + request.getUserId(), null));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER') or #userId == authentication.principal.userId")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.success("User retrieved successfully",
            userQueryService.getUserById(userId)));
    }

    @GetMapping("/user")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "Get user by username")
    public ResponseEntity<ApiResponse<UserDTO>> getUserByUsername(@RequestParam String username) {
        return ResponseEntity.ok(ApiResponse.success("User retrieved successfully",
            userQueryService.getUserByUsername(username)));
    }

    /**
     * Cursor-based pagination: list users ordered by id ASC.
     * Client passes the last seen id as {@code cursor} to fetch the next page.
     * Response includes {@code nextCursor} which is null on the last page.
     */
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Operation(summary = "List users with cursor pagination (admin/manager only)")
    public ResponseEntity<ApiResponse<CursorPage<UserDTO>>> listUsersByCursor(
        @RequestParam(required = false) Long cursor,
        @RequestParam(defaultValue = "20") int size
    ) {
        CursorPage<UserDTO> page = userQueryService.listUsersByCursor(cursor, size);
        return ResponseEntity.ok(ApiResponse.success("Users retrieved", page));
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
            hasPermission));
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
            hasRole));
    }
}
