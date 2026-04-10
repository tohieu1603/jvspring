package com.example.review_service.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SentimentResult {

    /** Sentiment label: POSITIVE, NEGATIVE, or NEUTRAL */
    private String sentiment;

    /** Confidence score from 0.0 to 1.0 */
    private double score;

    /** One-line summary in Vietnamese */
    private String summary;
}
