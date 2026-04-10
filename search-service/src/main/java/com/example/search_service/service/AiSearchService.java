package com.example.search_service.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.search_service.dto.SearchRequest;
import com.example.search_service.entity.ProductDocument;
import com.example.search_service.ai.OpenAiClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microservices.common.dto.PageResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * AI-powered search layer that sits on top of the existing SearchApplicationService.
 * <p>
 * On any AI failure the methods fall back to plain keyword search so the
 * service stays fully functional without an OpenAI key.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiSearchService {

    private final OpenAiClient openAiClient;
    private final SearchApplicationService searchService;
    private final ObjectMapper objectMapper;

    // -------------------------------------------------------------------------
    // System prompts (package-private for testability)
    // -------------------------------------------------------------------------

    static final String INTENT_SYSTEM_PROMPT = """
            You are a search query parser for a Vietnamese e-commerce platform.
            Given a natural language query (possibly Vietnamese), extract search intent as JSON.
            Respond ONLY with a valid JSON object — no markdown, no explanation.
            Schema:
            {
              "keywords": "<concise English/Vietnamese search term>",
              "brand": "<brand name or null>",
              "categoryName": "<category or null>",
              "minPrice": <number or null>,
              "maxPrice": <number or null>,
              "sortBy": "<relevance|price_asc|price_desc|newest or null>"
            }
            Examples:
            - "tìm laptop dưới 20 triệu" → {"keywords":"laptop","brand":null,"categoryName":"laptop","minPrice":null,"maxPrice":20000000,"sortBy":"price_asc"}
            - "điện thoại Samsung rẻ nhất" → {"keywords":"điện thoại","brand":"Samsung","categoryName":null,"minPrice":null,"maxPrice":null,"sortBy":"price_asc"}
            - "tai nghe bluetooth" → {"keywords":"tai nghe bluetooth","brand":null,"categoryName":null,"minPrice":null,"maxPrice":null,"sortBy":"relevance"}
            """;

    static final String SUGGEST_SYSTEM_PROMPT = """
            You are an autocomplete engine for a Vietnamese e-commerce search bar.
            Given a partial search term, return 5 concise, relevant product search suggestions.
            Respond ONLY with a JSON array of strings — no markdown, no explanation.
            Example: ["laptop gaming", "laptop văn phòng", "laptop học sinh", "laptop dell", "laptop asus"]
            """;

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Semantic search: AI extracts intent/filters from natural language, then
     * delegates to the existing full-text search.
     * Falls back to plain keyword search if AI fails.
     */
    public PageResponse<ProductDocument> semanticSearch(String query, int page, int size) {
        log.debug("AI semantic search query='{}' page={} size={}", query, page, size);

        SearchRequest searchRequest = buildSearchRequestFromAi(query, page, size);
        return searchService.searchProducts(searchRequest);
    }

    /**
     * AI-powered autocomplete suggestions.
     * Falls back to the existing prefix-based suggestions if AI fails.
     */
    public List<String> smartSuggest(String query) {
        log.debug("AI smart suggest query='{}'", query);

        if (query == null || query.isBlank()) {
            return List.of();
        }

        try {
            String aiReply = openAiClient.chat(SUGGEST_SYSTEM_PROMPT, query);
            if (aiReply == null || aiReply.isBlank()) {
                log.warn("AI suggest returned empty reply, falling back");
                return searchService.getSuggestions(query, 5);
            }

            List<String> suggestions = objectMapper.readValue(
                    aiReply.trim(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)
            );
            log.debug("AI suggestions count={}", suggestions.size());
            return suggestions;

        } catch (Exception e) {
            log.warn("AI suggest failed ({}), falling back to prefix search", e.getMessage());
            return searchService.getSuggestions(query, 5);
        }
    }

    // -------------------------------------------------------------------------
    // Image Search
    // -------------------------------------------------------------------------

    static final String IMAGE_SEARCH_PROMPT = """
            You are a product identification AI for a Vietnamese e-commerce platform.
            Analyze the product image and extract search information as JSON.
            Respond ONLY with a valid JSON object — no markdown, no explanation.
            Schema:
            {
              "keywords": "<product name/type in Vietnamese>",
              "brand": "<brand if visible, or null>",
              "categoryName": "<product category or null>",
              "color": "<color if visible, or null>",
              "description": "<brief 1-sentence Vietnamese description>"
            }
            Examples:
            - A Nike shoe image → {"keywords":"giày thể thao","brand":"Nike","categoryName":"giày","color":"đen","description":"Giày thể thao Nike màu đen, thiết kế năng động"}
            - A Samsung phone image → {"keywords":"điện thoại Samsung","brand":"Samsung","categoryName":"điện thoại","color":null,"description":"Điện thoại Samsung Galaxy"}
            """;

    /**
     * Image search: AI analyzes the uploaded image, extracts product info,
     * then searches Elasticsearch with extracted keywords.
     * Falls back gracefully if AI vision fails.
     */
    public PageResponse<ProductDocument> imageSearch(String base64Image, String mimeType, int page, int size) {
        log.debug("AI image search, mimeType={}, page={}, size={}", mimeType, page, size);

        try {
            String aiReply = openAiClient.chatWithImage(base64Image, mimeType, IMAGE_SEARCH_PROMPT);

            if (aiReply == null || aiReply.isBlank()) {
                log.warn("AI image analysis returned empty, no results");
                return emptyPage(page, size);
            }

            ImageIntentResponse intent = objectMapper.readValue(aiReply.trim(), ImageIntentResponse.class);
            log.info("AI image analysis: keywords='{}' brand='{}' category='{}' color='{}'",
                    intent.keywords, intent.brand, intent.categoryName, intent.color);

            // Build search query from image analysis
            String searchQuery = intent.keywords != null ? intent.keywords : "";
            if (intent.brand != null) searchQuery += " " + intent.brand;
            if (intent.color != null) searchQuery += " " + intent.color;

            SearchRequest request = SearchRequest.builder()
                    .query(searchQuery.trim())
                    .brand(intent.brand)
                    .page(page)
                    .size(size)
                    .build();

            return searchService.searchProducts(request);

        } catch (Exception e) {
            log.error("AI image search failed: {}", e.getMessage());
            return emptyPage(page, size);
        }
    }

    /**
     * Returns the AI's description of the image without searching.
     * Useful for frontend to show "Tìm thấy: Giày Nike đen" before results load.
     */
    public ImageIntentResponse analyzeImage(String base64Image, String mimeType) {
        try {
            String aiReply = openAiClient.chatWithImage(base64Image, mimeType, IMAGE_SEARCH_PROMPT);
            if (aiReply == null || aiReply.isBlank()) return null;
            return objectMapper.readValue(aiReply.trim(), ImageIntentResponse.class);
        } catch (Exception e) {
            log.error("AI image analysis failed: {}", e.getMessage());
            return null;
        }
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private SearchRequest buildSearchRequestFromAi(String query, int page, int size) {
        try {
            String aiReply = openAiClient.chat(INTENT_SYSTEM_PROMPT, query);

            if (aiReply == null || aiReply.isBlank()) {
                log.warn("AI intent parse returned empty reply, falling back to plain search");
                return plainRequest(query, page, size);
            }

            IntentResponse intent = objectMapper.readValue(aiReply.trim(), IntentResponse.class);
            log.debug("AI intent parsed: keywords='{}' brand='{}' maxPrice={} sortBy='{}'",
                    intent.keywords, intent.brand, intent.maxPrice, intent.sortBy);

            return SearchRequest.builder()
                    .query(intent.keywords != null ? intent.keywords : query)
                    .brand(intent.brand)
                    .minPrice(intent.minPrice)
                    .maxPrice(intent.maxPrice)
                    .sortBy(intent.sortBy != null ? intent.sortBy : "relevance")
                    .page(page)
                    .size(size)
                    .build();

        } catch (Exception e) {
            log.warn("AI intent parse failed ({}), falling back to plain search", e.getMessage());
            return plainRequest(query, page, size);
        }
    }

    private static SearchRequest plainRequest(String query, int page, int size) {
        return SearchRequest.builder()
                .query(query)
                .page(page)
                .size(size)
                .build();
    }

    @SuppressWarnings("unchecked")
    private static <T> PageResponse<T> emptyPage(int page, int size) {
        return PageResponse.<T>builder()
                .content(List.of())
                .pageNumber(page)
                .pageSize(size)
                .totalElements(0)
                .totalPages(0)
                .first(page == 0)
                .last(true)
                .build();
    }

    // -------------------------------------------------------------------------
    // Inner DTOs for AI JSON responses
    // -------------------------------------------------------------------------

    /**
     * Maps the JSON object returned by the intent-extraction prompt.
     */
    static class IntentResponse {
        public String keywords;
        public String brand;
        public String categoryName;
        public Double minPrice;
        public Double maxPrice;
        public String sortBy;
    }

    /**
     * Maps the JSON object returned by the image analysis prompt.
     */
    public static class ImageIntentResponse {
        public String keywords;
        public String brand;
        public String categoryName;
        public String color;
        public String description;
    }
}
