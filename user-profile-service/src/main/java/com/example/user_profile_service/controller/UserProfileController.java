package com.example.user_profile_service.controller;

import com.example.user_profile_service.dto.AddressDTO;
import com.example.user_profile_service.dto.AddressRequest;
import com.example.user_profile_service.dto.UpdateProfileRequest;
import com.example.user_profile_service.dto.UserProfileDTO;
import com.example.user_profile_service.service.UserProfileApplicationService;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profiles")
@Tag(name = "User Profiles", description = "User profile and address management")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileApplicationService profileService;

    @GetMapping("/me")
    @Operation(summary = "Get or create current user profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> getMyProfile(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(profileService.getOrCreateProfile(user.getUserId())));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<ApiResponse<UserProfileDTO>> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateProfileRequest req) {
        return ResponseEntity.ok(ApiResponse.success(profileService.updateProfile(user.getUserId(), req)));
    }

    @GetMapping("/me/addresses")
    @Operation(summary = "List addresses for current user")
    public ResponseEntity<ApiResponse<List<AddressDTO>>> getAddresses(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(profileService.getAddresses(user.getUserId())));
    }

    @PostMapping("/me/addresses")
    @Operation(summary = "Add address for current user")
    public ResponseEntity<ApiResponse<AddressDTO>> addAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AddressRequest req) {
        AddressDTO address = profileService.addAddress(user.getUserId(), req);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Address created", address));
    }

    @PutMapping("/me/addresses/{id}")
    @Operation(summary = "Update an address")
    public ResponseEntity<ApiResponse<AddressDTO>> updateAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody AddressRequest req) {
        return ResponseEntity.ok(ApiResponse.success(profileService.updateAddress(user.getUserId(), id, req)));
    }

    @DeleteMapping("/me/addresses/{id}")
    @Operation(summary = "Delete an address")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id) {
        profileService.deleteAddress(user.getUserId(), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/me/addresses/{id}/default")
    @Operation(summary = "Set address as default")
    public ResponseEntity<ApiResponse<AddressDTO>> setDefault(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(profileService.setDefaultAddress(user.getUserId(), id)));
    }

    @GetMapping("/me/addresses/default")
    @Operation(summary = "Get default address")
    public ResponseEntity<ApiResponse<AddressDTO>> getDefault(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(profileService.getDefaultAddress(user.getUserId())));
    }

    /**
     * Internal service-to-service endpoint — KHÔNG yêu cầu JWT.
     * Verify ownership bằng userId query param (order-service đã xác thực user rồi).
     * Production: nên thêm internal-API-key header hoặc service mesh mTLS.
     */
    @GetMapping("/internal/addresses/{id}")
    @Operation(summary = "Internal: resolve address by id for service-to-service (order → profile)")
    public ResponseEntity<AddressDTO> getAddressInternal(
            @PathVariable Long id,
            @RequestParam Long userId) {
        return ResponseEntity.ok(profileService.getAddressByIdInternal(userId, id));
    }
}
