package com.example.recommendation_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single AI-generated product recommendation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationDTO {

    private Long productId;

    private String productName;

    /** Reason for recommendation in Vietnamese. */
    private String reason;

    /** Relevance score between 0.0 and 1.0. */
    private Double score;
}
