package com.example.search_service.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.search_service.service.AiSearchService;
import com.example.search_service.entity.ProductDocument;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * AI-powered search endpoints.
 * Both endpoints are public (no auth required) — consistent with the
 * existing /api/search and /api/search/suggest endpoints.
 */
@RestController
@RequestMapping("/api/search/ai")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "AI Search", description = "AI-powered semantic search endpoints")
public class AiSearchController {

    private final AiSearchService aiSearchService;

    /**
     * GET /api/search/ai?q=...&page=0&size=20
     * Natural-language semantic search — AI extracts intent, then queries Elasticsearch.
     */
    @GetMapping
    @Operation(
            summary = "AI semantic search",
            description = "Understands natural language queries (including Vietnamese). "
                    + "Falls back to regular keyword search if the AI service is unavailable."
    )
    public ResponseEntity<ApiResponse<PageResponse<ProductDocument>>> semanticSearch(
            @RequestParam("q") String query,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {

        log.debug("AI semantic search request query='{}' page={} size={}", query, page, size);
        PageResponse<ProductDocument> result = aiSearchService.semanticSearch(query, page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/search/ai/suggest?q=...
     * AI-powered autocomplete — returns up to 5 contextually relevant suggestions.
     */
    @GetMapping("/suggest")
    @Operation(
            summary = "AI smart suggest",
            description = "Generates relevant search suggestions using AI. "
                    + "Falls back to prefix-based suggestions if the AI service is unavailable."
    )
    public ResponseEntity<ApiResponse<List<String>>> smartSuggest(
            @RequestParam("q") String query) {

        log.debug("AI smart suggest request query='{}'", query);
        List<String> suggestions = aiSearchService.smartSuggest(query);
        return ResponseEntity.ok(ApiResponse.success(suggestions));
    }
}
