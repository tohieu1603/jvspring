package com.example.review_service.dto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RatingSummaryDTO {
    private String productId;
    private double averageRating;
    private long totalReviews;
    private Map<Integer, Long> ratingDistribution;
}
