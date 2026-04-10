package com.example.review_service.dto;

import java.util.Map;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReviewSummaryDTO {

    private String productId;

    private int totalReviews;

    private double averageRating;

    /** AI-generated overall summary in Vietnamese */
    private String aiSummary;

    /** What customers like (Vietnamese) */
    private String positiveHighlights;

    /** What customers dislike (Vietnamese) */
    private String negativeHighlights;

    /** Sentiment label → count, e.g. {POSITIVE: 10, NEGATIVE: 2, NEUTRAL: 1} */
    private Map<String, Integer> sentimentDistribution;
}
