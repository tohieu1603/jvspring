package com.example.recommendation_service.controller;

import com.example.recommendation_service.dto.RecordActivityRequest;
import com.example.recommendation_service.dto.RecommendationResponse;
import com.example.recommendation_service.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST interface for the recommendation engine.
 *
 * <ul>
 *   <li>GET  /api/recommendations        – AI-generated recommendations for a user</li>
 *   <li>POST /api/recommendations/activity – Record a user activity (testing / client tracking)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Recommendations", description = "AI-powered product recommendation endpoints")
public class RecommendationController {

    private final RecommendationService recommendationService;

    /**
     * Returns AI-generated product recommendations for a given user.
     *
     * @param userId user to generate recommendations for
     * @param count  number of recommendations (default 5, max 20)
     */
    @GetMapping
    @Operation(summary = "Get AI product recommendations for a user")
    public ResponseEntity<RecommendationResponse> getRecommendations(
            @Parameter(description = "Target user ID", required = true)
            @RequestParam Long userId,
            @Parameter(description = "Number of recommendations to return (1-20)")
            @RequestParam(defaultValue = "5") int count) {

        int safeCount = Math.min(Math.max(count, 1), 20);
        log.info("Recommendation request: userId={} count={}", userId, safeCount);

        RecommendationResponse response = recommendationService.getRecommendations(userId, safeCount);
        return ResponseEntity.ok(response);
    }

    /**
     * Records a user activity event for use in future recommendations.
     * Primarily intended for manual testing and client-side activity tracking.
     */
    @PostMapping("/activity")
    @Operation(summary = "Record a user activity (VIEW, PURCHASE, CART_ADD, WISHLIST)")
    public ResponseEntity<Void> recordActivity(@Valid @RequestBody RecordActivityRequest request) {
        log.info("Recording activity: userId={} type={} productId={}",
                 request.getUserId(), request.getActivityType(), request.getProductId());

        recommendationService.recordActivity(
            request.getUserId(),
            request.getActivityType(),
            request.getProductId(),
            request.getProductName(),
            request.getCategoryName()
        );

        return ResponseEntity.ok().build();
    }
}
