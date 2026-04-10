package com.example.analytics_service.controller;

import com.example.analytics_service.service.AnalyticsApplicationService;
import com.example.analytics_service.dto.DailySummaryDTO;
import com.example.analytics_service.dto.EventDTO;
import com.example.analytics_service.dto.OrderStatsDTO;
import com.example.analytics_service.dto.RevenueSummaryDTO;
import com.example.analytics_service.dto.TopProductDTO;
import com.example.analytics_service.dto.TrackEventRequest;
import com.example.analytics_service.dto.UserStatsDTO;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Event tracking and reporting")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsApplicationService analyticsService;

    @PostMapping("/events")
    @Operation(summary = "Track an analytics event (public, no auth required)")
    public ResponseEntity<ApiResponse<EventDTO>> trackEvent(
            @Valid @RequestBody TrackEventRequest request) {
        EventDTO dto = analyticsService.trackEvent(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Event tracked", dto));
    }

    @GetMapping("/events")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List events with optional filters (ADMIN)")
    public ResponseEntity<ApiResponse<PageResponse<EventDTO>>> getEvents(
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Instant effectiveFrom = from != null ? from : Instant.EPOCH;
        Instant effectiveTo = to != null ? to : Instant.now();

        PageResponse<EventDTO> result = analyticsService.getEvents(eventType, effectiveFrom, effectiveTo, page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/reports/daily")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get daily summary for a specific date (ADMIN)")
    public ResponseEntity<ApiResponse<DailySummaryDTO>> getDailySummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        DailySummaryDTO dto = analyticsService.getDailySummary(date);
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    @GetMapping("/reports/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get revenue summary for a date range (ADMIN)")
    public ResponseEntity<ApiResponse<RevenueSummaryDTO>> getRevenueSummary(
            @RequestParam Instant from,
            @RequestParam Instant to) {
        RevenueSummaryDTO dto = analyticsService.getRevenueSummary(from, to);
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    @GetMapping("/reports/top-products")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get top viewed products for a date range (ADMIN)")
    public ResponseEntity<ApiResponse<List<TopProductDTO>>> getTopProducts(
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(defaultValue = "10") int limit) {
        List<TopProductDTO> dtos = analyticsService.getTopProducts(from, to, limit);
        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/reports/orders")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get order statistics for a date range (ADMIN)")
    public ResponseEntity<ApiResponse<OrderStatsDTO>> getOrderStats(
            @RequestParam Instant from,
            @RequestParam Instant to) {
        OrderStatsDTO dto = analyticsService.getOrderStats(from, to);
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    @GetMapping("/reports/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user statistics for a date range (ADMIN)")
    public ResponseEntity<ApiResponse<UserStatsDTO>> getUserStats(
            @RequestParam Instant from,
            @RequestParam Instant to) {
        UserStatsDTO dto = analyticsService.getUserStats(from, to);
        return ResponseEntity.ok(ApiResponse.success(dto));
    }
}
