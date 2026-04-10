package com.example.recommendation_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * Response envelope wrapping AI-generated recommendations for a user.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationResponse {

    private Long userId;

    private List<RecommendationDTO> recommendations;

    private Instant generatedAt;
}
