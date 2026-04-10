package com.example.analytics_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailySummaryDTO {

    private Long id;
    private LocalDate date;
    private long totalOrders;
    private BigDecimal totalRevenue;
    private long totalUsers;
    private long newUsers;
    private long totalProductViews;
    private long totalSearches;
    private Instant createdAt;
    private Instant updatedAt;
}
