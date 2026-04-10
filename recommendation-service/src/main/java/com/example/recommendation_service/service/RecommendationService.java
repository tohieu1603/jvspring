package com.example.recommendation_service.service;

import com.example.recommendation_service.dto.RecommendationDTO;
import com.example.recommendation_service.dto.RecommendationResponse;
import com.example.recommendation_service.entity.UserActivityJpaEntity;
import com.example.recommendation_service.repository.UserActivityRepository;
import com.example.recommendation_service.ai.OpenAiClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Core application service for AI-driven product recommendations.
 *
 * <p>Flow:
 * 1. Load user's recent activity history from the database.
 * 2. Build a Vietnamese-language context string summarising purchases and views.
 * 3. Prompt OpenAI to suggest relevant products and parse the JSON response.
 * 4. Return graceful empty list if AI call fails.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationService {

    private static final int MAX_HISTORY_SIZE = 20;

    private final UserActivityRepository activityRepository;
    private final OpenAiClient openAiClient;
    private final ObjectMapper objectMapper;

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Generates AI-powered product recommendations for a user.
     *
     * @param userId target user
     * @param count  number of recommendations requested
     * @return response envelope with recommendation list (empty on AI failure)
     */
    @Transactional(readOnly = true)
    public RecommendationResponse getRecommendations(Long userId, int count) {
        List<UserActivityJpaEntity> recentActivities =
            activityRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(0, MAX_HISTORY_SIZE));

        if (recentActivities.isEmpty()) {
            log.info("No activity history found for userId={}, returning empty recommendations", userId);
            return buildResponse(userId, Collections.emptyList());
        }

        String contextString = buildContextString(recentActivities);
        List<RecommendationDTO> recommendations = askAiForRecommendations(contextString, count, userId);

        return buildResponse(userId, recommendations);
    }

    /**
     * Persists a single user activity record.
     *
     * @param userId       user who performed the action
     * @param activityType one of VIEW | PURCHASE | CART_ADD | WISHLIST
     * @param productId    product involved
     * @param productName  human-readable product name
     * @param categoryName optional category name
     */
    @Transactional
    public void recordActivity(Long userId, String activityType,
                               Long productId, String productName, String categoryName) {
        UserActivityJpaEntity entity = UserActivityJpaEntity.builder()
            .userId(userId)
            .activityType(activityType)
            .productId(productId)
            .productName(productName)
            .categoryName(categoryName)
            .createdAt(Instant.now())
            .build();

        activityRepository.save(entity);
        log.debug("Saved activity: userId={} type={} product={}", userId, activityType, productName);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Summarises the user's activity history as a Vietnamese-language context string
     * to feed into the AI prompt.
     */
    private String buildContextString(List<UserActivityJpaEntity> activities) {
        Map<String, List<UserActivityJpaEntity>> byType = activities.stream()
            .collect(Collectors.groupingBy(UserActivityJpaEntity::getActivityType));

        StringBuilder sb = new StringBuilder();

        List<UserActivityJpaEntity> purchases = byType.getOrDefault("PURCHASE", List.of());
        if (!purchases.isEmpty()) {
            String productNames = purchases.stream()
                .map(UserActivityJpaEntity::getProductName)
                .distinct()
                .collect(Collectors.joining(", "));
            sb.append("User đã mua: ").append(productNames).append(". ");
        }

        List<UserActivityJpaEntity> views = byType.getOrDefault("VIEW", List.of());
        if (!views.isEmpty()) {
            String viewedNames = views.stream()
                .map(UserActivityJpaEntity::getProductName)
                .distinct()
                .collect(Collectors.joining(", "));
            sb.append("User đã xem: ").append(viewedNames).append(". ");
        }

        List<UserActivityJpaEntity> cartAdds = byType.getOrDefault("CART_ADD", List.of());
        if (!cartAdds.isEmpty()) {
            String cartNames = cartAdds.stream()
                .map(UserActivityJpaEntity::getProductName)
                .distinct()
                .collect(Collectors.joining(", "));
            sb.append("User đã thêm vào giỏ: ").append(cartNames).append(". ");
        }

        List<String> categories = activities.stream()
            .map(UserActivityJpaEntity::getCategoryName)
            .filter(c -> c != null && !c.isBlank())
            .distinct()
            .collect(Collectors.toList());
        if (!categories.isEmpty()) {
            sb.append("Danh mục quan tâm: ").append(String.join(", ", categories)).append(".");
        }

        return sb.toString();
    }

    /**
     * Calls OpenAI to generate recommendations; returns empty list on any error.
     */
    private List<RecommendationDTO> askAiForRecommendations(String context, int count, Long userId) {
        String systemPrompt = """
            Bạn là hệ thống gợi ý sản phẩm thương mại điện tử. \
            Dựa trên lịch sử hoạt động của người dùng, hãy gợi ý sản phẩm phù hợp. \
            Trả về CHÍNH XÁC một JSON array, không có text nào khác. \
            Mỗi phần tử có các trường: productName (string), reason (string, tiếng Việt), score (number 0.0-1.0).""";

        String userMessage = String.format(
            "Lịch sử: %s\n\nHãy gợi ý %d sản phẩm phù hợp. " +
            "Trả về JSON array: [{\"productName\": \"...\", \"reason\": \"...\", \"score\": 0.0}]",
            context, count);

        try {
            String aiResponse = openAiClient.chat(systemPrompt, userMessage);
            if (aiResponse == null || aiResponse.isBlank()) {
                log.warn("Empty AI response for userId={}", userId);
                return Collections.emptyList();
            }

            return parseAiResponse(aiResponse, userId);
        } catch (Exception e) {
            log.error("AI recommendation failed for userId={}: {}", userId, e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Parses the JSON array returned by OpenAI into RecommendationDTO objects.
     * Strips markdown code fences if present.
     */
    private List<RecommendationDTO> parseAiResponse(String rawResponse, Long userId) {
        try {
            // Strip optional markdown code fences
            String json = rawResponse.trim();
            if (json.startsWith("```")) {
                int start = json.indexOf('[');
                int end   = json.lastIndexOf(']');
                if (start != -1 && end != -1) {
                    json = json.substring(start, end + 1);
                }
            }

            List<Map<String, Object>> parsed =
                objectMapper.readValue(json, new TypeReference<>() {});

            return parsed.stream()
                .map(item -> RecommendationDTO.builder()
                    .productId(null)   // AI does not know internal IDs
                    .productName(String.valueOf(item.getOrDefault("productName", "")))
                    .reason(String.valueOf(item.getOrDefault("reason", "")))
                    .score(toDouble(item.getOrDefault("score", 0.5)))
                    .build())
                .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to parse AI response for userId={}: {} | raw={}",
                      userId, e.getMessage(), rawResponse);
            return Collections.emptyList();
        }
    }

    private Double toDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(String.valueOf(value)); }
        catch (NumberFormatException ex) { return 0.5; }
    }

    private RecommendationResponse buildResponse(Long userId, List<RecommendationDTO> recommendations) {
        return RecommendationResponse.builder()
            .userId(userId)
            .recommendations(recommendations)
            .generatedAt(Instant.now())
            .build();
    }
}
