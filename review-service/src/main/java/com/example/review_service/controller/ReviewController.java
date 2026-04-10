package com.example.review_service.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

import com.example.review_service.dto.CreateReviewRequest;
import com.example.review_service.dto.RatingSummaryDTO;
import com.example.review_service.dto.ReviewDTO;
import com.example.review_service.dto.UpdateReviewRequest;
import com.example.review_service.service.ReviewApplicationService;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewApplicationService reviewService;

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewDTO>> createReview(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateReviewRequest request) {
        ReviewDTO dto = reviewService.createReview(user.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Review created", dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReviewDTO>> getReview(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getReview(id)));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<PageResponse<ReviewDTO>>> getProductReviews(
            @PathVariable String productId,
            @RequestParam(defaultValue = "0") int page,
            @Max(100) @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getProductReviews(productId, page, size)));
    }

    @GetMapping("/product/{productId}/summary")
    public ResponseEntity<ApiResponse<RatingSummaryDTO>> getProductRatingSummary(
            @PathVariable String productId) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getProductRatingSummary(productId)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<PageResponse<ReviewDTO>>> getMyReviews(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @Max(100) @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getMyReviews(user.getUserId(), page, size)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReviewDTO>> updateReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Review updated", reviewService.updateReview(id, user.getUserId(), request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        reviewService.deleteReview(id, user.getUserId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReviewDTO>> approveReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        // Pass admin flag to service so authorization is enforced at both layers
        return ResponseEntity.ok(ApiResponse.success("Review approved",
                reviewService.approveReview(id, user.hasRole("ADMIN"))));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ReviewDTO>> rejectReview(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        // Pass admin flag to service so authorization is enforced at both layers
        return ResponseEntity.ok(ApiResponse.success("Review rejected",
                reviewService.rejectReview(id, user.hasRole("ADMIN"))));
    }
}
