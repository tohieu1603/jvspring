package com.example.review_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.review_service.dto.ReviewSummaryDTO;
import com.example.review_service.dto.SentimentResult;
import com.example.review_service.service.ReviewAiService;
import com.example.review_service.service.ReviewApplicationService;
import com.example.review_service.dto.ReviewDTO;
import com.microservices.common.dto.ApiResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Slf4j
public class ReviewAiController {

    private final ReviewAiService reviewAiService;
    private final ReviewApplicationService reviewApplicationService;

    /**
     * GET /api/reviews/{reviewId}/sentiment
     * Fetches the review by id then analyzes its sentiment with AI.
     */
    @GetMapping("/{reviewId}/sentiment")
    public ResponseEntity<ApiResponse<SentimentResult>> analyzeReviewSentiment(
            @PathVariable Long reviewId) {

        ReviewDTO review = reviewApplicationService.getReview(reviewId);
        String text = buildText(review);

        SentimentResult result = reviewAiService.analyzeSentiment(text);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/reviews/product/{productId}/ai-summary
     * Returns an AI-powered summary of all reviews for the given product.
     */
    @GetMapping("/product/{productId}/ai-summary")
    public ResponseEntity<ApiResponse<ReviewSummaryDTO>> getProductReviewSummary(
            @PathVariable String productId) {

        ReviewSummaryDTO summary = reviewAiService.summarizeReviews(productId);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    // --- private helpers ---

    private String buildText(ReviewDTO review) {
        StringBuilder sb = new StringBuilder();
        if (review.getTitle() != null && !review.getTitle().isBlank()) {
            sb.append(review.getTitle()).append(". ");
        }
        if (review.getComment() != null && !review.getComment().isBlank()) {
            sb.append(review.getComment());
        }
        return sb.toString().trim();
    }
}
