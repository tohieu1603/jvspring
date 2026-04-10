package com.example.wishlist_service.controller;

import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.wishlist_service.dto.AddToWishlistRequest;
import com.example.wishlist_service.dto.WishlistItemDTO;
import com.example.wishlist_service.dto.WishlistPageResponse;
import com.example.wishlist_service.service.WishlistApplicationService;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.security.AuthenticatedUser;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistApplicationService wishlistService;

    @PostMapping
    public ResponseEntity<ApiResponse<WishlistItemDTO>> addToWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody AddToWishlistRequest request) {
        WishlistItemDTO dto = wishlistService.addToWishlist(user.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Added to wishlist", dto));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> removeFromWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productId) {
        wishlistService.removeFromWishlist(user.getUserId(), productId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Returns the user's paginated wishlist.
     * The response includes a {@code warnings} list for any items filtered out
     * because the product is no longer active in catalog-service.
     */
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<WishlistPageResponse>> getMyWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @Max(100) @RequestParam(defaultValue = "20") int size) {
        WishlistPageResponse result = wishlistService.getMyWishlist(user.getUserId(), page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/my/count")
    public ResponseEntity<ApiResponse<Long>> getWishlistCount(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(ApiResponse.success(wishlistService.getWishlistCount(user.getUserId())));
    }

    @GetMapping("/my/check/{productId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> isInWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productId) {
        boolean inWishlist = wishlistService.isInWishlist(user.getUserId(), productId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("inWishlist", inWishlist)));
    }

    @DeleteMapping("/my/clear")
    public ResponseEntity<Void> clearWishlist(
            @AuthenticationPrincipal AuthenticatedUser user) {
        wishlistService.clearWishlist(user.getUserId());
        return ResponseEntity.noContent().build();
    }

    /**
     * Re-fetches latest product data (name, price, imageUrl) from catalog-service
     * for all items in the authenticated user's wishlist.
     *
     * @return number of items whose cached data was updated
     */
    @PutMapping("/my/refresh")
    public ResponseEntity<ApiResponse<Integer>> refreshProductData(
            @AuthenticationPrincipal AuthenticatedUser user) {
        int updated = wishlistService.refreshProductData(user.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Product data refreshed", updated));
    }

    /**
     * Removes all wishlist entries for a given product across all users.
     * Intended for internal/admin use when a product is deleted.
     *
     * @param productId the deleted product's ID
     * @return number of wishlist entries removed
     */
    @DeleteMapping("/admin/product/{productId}")
    public ResponseEntity<ApiResponse<Integer>> removeByProductId(
            @PathVariable String productId) {
        int removed = wishlistService.removeByProductId(productId);
        return ResponseEntity.ok(ApiResponse.success("Removed " + removed + " wishlist entries", removed));
    }
}
