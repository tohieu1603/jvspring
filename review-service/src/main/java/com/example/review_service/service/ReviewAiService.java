package com.example.review_service.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.review_service.dto.ReviewSummaryDTO;
import com.example.review_service.dto.SentimentResult;
import com.example.review_service.entity.ReviewJpaEntity;
import com.example.review_service.repository.ReviewRepository;
import com.example.review_service.ai.OpenAiClient;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewAiService {

    private static final String SENTIMENT_POSITIVE = "POSITIVE";
    private static final String SENTIMENT_NEGATIVE = "NEGATIVE";
    private static final String SENTIMENT_NEUTRAL = "NEUTRAL";

    private final OpenAiClient openAiClient;
    private final ReviewRepository reviewRepository;
    private final ObjectMapper objectMapper;

    /**
     * Analyzes sentiment of a single review text.
     * Falls back to NEUTRAL if the AI call fails or the response cannot be parsed.
     */
    @Transactional(readOnly = true)
    public SentimentResult analyzeSentiment(String reviewText) {
        String systemPrompt = """
                Bạn là hệ thống phân tích cảm xúc đánh giá sản phẩm.
                Hãy phân tích đoạn văn bản sau và trả về JSON hợp lệ theo định dạng:
                {"sentiment": "POSITIVE|NEGATIVE|NEUTRAL", "score": <số thực 0.0-1.0>, "summary": "<tóm tắt một dòng bằng tiếng Việt>"}
                Chỉ trả về JSON, không giải thích thêm.
                """;

        try {
            String response = openAiClient.chat(systemPrompt, reviewText);
            if (response == null) {
                log.warn("AI returned null for sentiment analysis, using fallback");
                return neutralFallback();
            }
            return parseSentimentResponse(response);
        } catch (Exception e) {
            log.error("Sentiment analysis failed: {}", e.getMessage());
            return neutralFallback();
        }
    }

    /**
     * Fetches all reviews for a product and asks AI to produce a Vietnamese summary.
     * Falls back to basic statistics without AI content if the AI call fails.
     */
    @Transactional(readOnly = true)
    public ReviewSummaryDTO summarizeReviews(String productId) {
        List<ReviewJpaEntity> reviews = reviewRepository.findByProductId(
                productId, org.springframework.data.domain.Pageable.unpaged()).getContent();

        int totalReviews = reviews.size();
        double averageRating = reviews.stream()
                .mapToInt(ReviewJpaEntity::getRating)
                .average()
                .orElse(0.0);

        // Count sentiment distribution by analyzing each review
        Map<String, Integer> sentimentDistribution = new HashMap<>();
        sentimentDistribution.put(SENTIMENT_POSITIVE, 0);
        sentimentDistribution.put(SENTIMENT_NEGATIVE, 0);
        sentimentDistribution.put(SENTIMENT_NEUTRAL, 0);

        for (ReviewJpaEntity review : reviews) {
            String text = buildReviewText(review);
            SentimentResult result = analyzeSentiment(text);
            String label = result.getSentiment() != null ? result.getSentiment() : SENTIMENT_NEUTRAL;
            sentimentDistribution.merge(label, 1, Integer::sum);
        }

        // Build base DTO with fallback values
        ReviewSummaryDTO.ReviewSummaryDTOBuilder builder = ReviewSummaryDTO.builder()
                .productId(productId)
                .totalReviews(totalReviews)
                .averageRating(averageRating)
                .sentimentDistribution(sentimentDistribution)
                .aiSummary("Không có dữ liệu tóm tắt AI.")
                .positiveHighlights("Không có dữ liệu.")
                .negativeHighlights("Không có dữ liệu.");

        if (reviews.isEmpty()) {
            return builder.aiSummary("Chưa có đánh giá nào cho sản phẩm này.").build();
        }

        // Concatenate review texts for the AI summary call
        String allReviewsText = reviews.stream()
                .map(r -> String.format("- [%d sao] %s: %s", r.getRating(),
                        r.getTitle() != null ? r.getTitle() : "",
                        r.getComment() != null ? r.getComment() : ""))
                .collect(Collectors.joining("\n"));

        String systemPrompt = """
                Bạn là hệ thống phân tích đánh giá sản phẩm.
                Dựa trên danh sách đánh giá của khách hàng, hãy trả về JSON hợp lệ theo định dạng:
                {
                  "aiSummary": "<tóm tắt tổng thể bằng tiếng Việt, 2-3 câu>",
                  "positiveHighlights": "<những điểm khách hàng thích, dạng liệt kê bằng tiếng Việt>",
                  "negativeHighlights": "<những điểm khách hàng không thích, dạng liệt kê bằng tiếng Việt>"
                }
                Chỉ trả về JSON, không giải thích thêm.
                """;

        try {
            String response = openAiClient.chat(systemPrompt, allReviewsText);
            if (response != null) {
                builder = applyAiSummary(builder, response);
            } else {
                log.warn("AI returned null for product summary, returning basic stats");
            }
        } catch (Exception e) {
            log.error("Review summarization failed for product {}: {}", productId, e.getMessage());
        }

        return builder.build();
    }

    // --- private helpers ---

    private SentimentResult parseSentimentResponse(String json) {
        try {
            // Strip markdown code fences if present
            String cleaned = stripCodeFences(json);
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(cleaned, Map.class);

            String sentiment = normalizeSentiment((String) map.get("sentiment"));
            double score = toDouble(map.get("score"));
            String summary = (String) map.getOrDefault("summary", "");

            return SentimentResult.builder()
                    .sentiment(sentiment)
                    .score(score)
                    .summary(summary)
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse sentiment JSON '{}': {}", json, e.getMessage());
            return neutralFallback();
        }
    }

    private ReviewSummaryDTO.ReviewSummaryDTOBuilder applyAiSummary(
            ReviewSummaryDTO.ReviewSummaryDTOBuilder builder, String json) {
        try {
            String cleaned = stripCodeFences(json);
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(cleaned, Map.class);

            String aiSummary = (String) map.getOrDefault("aiSummary", "Không có dữ liệu tóm tắt AI.");
            String positive = (String) map.getOrDefault("positiveHighlights", "Không có dữ liệu.");
            String negative = (String) map.getOrDefault("negativeHighlights", "Không có dữ liệu.");

            return builder.aiSummary(aiSummary)
                    .positiveHighlights(positive)
                    .negativeHighlights(negative);
        } catch (Exception e) {
            log.warn("Failed to parse summary JSON: {}", e.getMessage());
            return builder;
        }
    }

    private String buildReviewText(ReviewJpaEntity review) {
        StringBuilder sb = new StringBuilder();
        if (review.getTitle() != null && !review.getTitle().isBlank()) {
            sb.append(review.getTitle()).append(". ");
        }
        if (review.getComment() != null && !review.getComment().isBlank()) {
            sb.append(review.getComment());
        }
        return sb.toString().trim();
    }

    private String normalizeSentiment(String raw) {
        if (raw == null) return SENTIMENT_NEUTRAL;
        return switch (raw.toUpperCase()) {
            case SENTIMENT_POSITIVE -> SENTIMENT_POSITIVE;
            case SENTIMENT_NEGATIVE -> SENTIMENT_NEGATIVE;
            default -> SENTIMENT_NEUTRAL;
        };
    }

    private double toDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        if (value instanceof String s) {
            try { return Double.parseDouble(s); } catch (NumberFormatException ignored) { }
        }
        return 0.5;
    }

    private String stripCodeFences(String text) {
        if (text == null) return "";
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private SentimentResult neutralFallback() {
        return SentimentResult.builder()
                .sentiment(SENTIMENT_NEUTRAL)
                .score(0.5)
                .summary("Không thể phân tích cảm xúc.")
                .build();
    }
}
