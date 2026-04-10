package com.example.analytics_service.service;

import com.example.analytics_service.dto.DailySummaryDTO;
import com.example.analytics_service.dto.EventDTO;
import com.example.analytics_service.dto.OrderStatsDTO;
import com.example.analytics_service.dto.RevenueSummaryDTO;
import com.example.analytics_service.dto.TopProductDTO;
import com.example.analytics_service.dto.TrackEventRequest;
import com.example.analytics_service.dto.UserStatsDTO;
import com.example.analytics_service.exception.SummaryNotFoundException;
import com.example.analytics_service.entity.DailySummaryJpaEntity;
import com.example.analytics_service.repository.DailySummaryJpaRepository;
import com.example.analytics_service.entity.EventJpaEntity;
import com.example.analytics_service.repository.EventJpaRepository;
import com.microservices.common.dto.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class AnalyticsApplicationService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsApplicationService.class);

    private final EventJpaRepository eventRepository;
    private final DailySummaryJpaRepository summaryRepository;

    public AnalyticsApplicationService(EventJpaRepository eventRepository,
                                       DailySummaryJpaRepository summaryRepository) {
        this.eventRepository = eventRepository;
        this.summaryRepository = summaryRepository;
    }

    // ---- Event Tracking ----

    @Transactional
    public EventDTO trackEvent(TrackEventRequest req) {
        EventJpaEntity entity = EventJpaEntity.create(
                req.getEventType(),
                req.getUserId(),
                req.getReferenceId(),
                req.getReferenceType(),
                req.getMetadata(),
                req.getIpAddress()
        );
        EventJpaEntity saved = eventRepository.save(entity);
        log.debug("Tracked event type={} userId={} referenceId={}", saved.getEventType(), saved.getUserId(), saved.getReferenceId());
        return toEventDTO(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<EventDTO> getEvents(String eventType, Instant from, Instant to, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<EventJpaEntity> result;
        if (eventType != null && !eventType.isBlank()) {
            result = eventRepository.findByEventTypeAndCreatedAtBetween(eventType, from, to, pageable);
        } else {
            result = eventRepository.findByCreatedAtBetween(from, to, pageable);
        }
        return toPageResponse(result);
    }

    // ---- Reports ----

    @Transactional(readOnly = true)
    public DailySummaryDTO getDailySummary(LocalDate date) {
        DailySummaryJpaEntity entity = summaryRepository.findByDate(date)
                .orElseThrow(() -> new SummaryNotFoundException(date));
        return toDailySummaryDTO(entity);
    }

    @Transactional(readOnly = true)
    public RevenueSummaryDTO getRevenueSummary(Instant from, Instant to) {
        List<String> paymentMetadata = eventRepository.findPaymentMetadataBetween(from, to);
        BigDecimal totalRevenue = parseRevenue(paymentMetadata);
        long totalOrders = eventRepository.countByEventTypeAndCreatedAtBetween("ORDER_PLACED", from, to);
        BigDecimal averageOrderValue = totalOrders > 0
                ? totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return RevenueSummaryDTO.builder()
                .totalRevenue(totalRevenue)
                .totalOrders(totalOrders)
                .averageOrderValue(averageOrderValue)
                .from(from)
                .to(to)
                .build();
    }

    @Transactional(readOnly = true)
    public List<TopProductDTO> getTopProducts(Instant from, Instant to, int limit) {
        List<Object[]> rows = eventRepository.findTopProductIds(from, to, PageRequest.of(0, limit));
        return rows.stream()
                .map(row -> TopProductDTO.builder()
                        .productId((String) row[0])
                        .productName((String) row[0]) // productName not stored, use productId as fallback
                        .viewCount((Long) row[1])
                        .orderCount(eventRepository.countByEventTypeAndCreatedAtBetween(
                                "ORDER_PLACED", from, to))
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderStatsDTO getOrderStats(Instant from, Instant to) {
        long totalOrders = eventRepository.countByEventTypeAndCreatedAtBetween("ORDER_PLACED", from, to);
        long completedOrders = eventRepository.countByEventTypeAndCreatedAtBetween("PAYMENT_COMPLETED", from, to);
        long cancelledOrders = eventRepository.countByEventTypeAndCreatedAtBetween("ORDER_CANCELLED", from, to);
        long pendingOrders = Math.max(0, totalOrders - completedOrders - cancelledOrders);

        List<String> paymentMetadata = eventRepository.findPaymentMetadataBetween(from, to);
        BigDecimal totalRevenue = parseRevenue(paymentMetadata);

        return OrderStatsDTO.builder()
                .totalOrders(totalOrders)
                .completedOrders(completedOrders)
                .pendingOrders(pendingOrders)
                .cancelledOrders(cancelledOrders)
                .totalRevenue(totalRevenue)
                .build();
    }

    @Transactional(readOnly = true)
    public UserStatsDTO getUserStats(Instant from, Instant to) {
        long totalUsers = eventRepository.countByEventTypeAndCreatedAtBetween("USER_REGISTERED", Instant.EPOCH, to);
        long newUsers = eventRepository.countByEventTypeAndCreatedAtBetween("USER_REGISTERED", from, to);
        long activeUsers = eventRepository.countDistinctActiveUsers(from, to);

        return UserStatsDTO.builder()
                .totalUsers(totalUsers)
                .newUsers(newUsers)
                .activeUsers(activeUsers)
                .build();
    }

    // ---- Private helpers ----

    /**
     * Parses revenue from a list of metadata JSON strings.
     * Expected metadata format: {"amount": 150000} or {"amount":"150000"}
     */
    private BigDecimal parseRevenue(List<String> metadataList) {
        BigDecimal total = BigDecimal.ZERO;
        for (String metadata : metadataList) {
            if (metadata == null || metadata.isBlank()) continue;
            try {
                int idx = metadata.indexOf("\"amount\"");
                if (idx == -1) continue;
                String after = metadata.substring(idx + 8).trim();
                // skip colon and whitespace
                int colonIdx = after.indexOf(':');
                if (colonIdx == -1) continue;
                String valueStr = after.substring(colonIdx + 1).trim()
                        .replace("\"", "")
                        .replaceAll("[^0-9.]", "");
                if (!valueStr.isEmpty()) {
                    total = total.add(new BigDecimal(valueStr));
                }
            } catch (Exception e) {
                log.warn("Failed to parse amount from metadata: {}", metadata);
            }
        }
        return total;
    }

    private EventDTO toEventDTO(EventJpaEntity e) {
        return EventDTO.builder()
                .id(e.getId())
                .eventType(e.getEventType())
                .userId(e.getUserId())
                .referenceId(e.getReferenceId())
                .referenceType(e.getReferenceType())
                .metadata(e.getMetadata())
                .ipAddress(e.getIpAddress())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private DailySummaryDTO toDailySummaryDTO(DailySummaryJpaEntity e) {
        return DailySummaryDTO.builder()
                .id(e.getId())
                .date(e.getDate())
                .totalOrders(e.getTotalOrders())
                .totalRevenue(e.getTotalRevenue())
                .totalUsers(e.getTotalUsers())
                .newUsers(e.getNewUsers())
                .totalProductViews(e.getTotalProductViews())
                .totalSearches(e.getTotalSearches())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private PageResponse<EventDTO> toPageResponse(Page<EventJpaEntity> page) {
        List<EventDTO> content = page.getContent().stream().map(this::toEventDTO).toList();
        return PageResponse.<EventDTO>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}
