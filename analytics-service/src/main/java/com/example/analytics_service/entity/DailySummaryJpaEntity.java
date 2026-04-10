package com.example.analytics_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_summaries")
public class DailySummaryJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    private long totalOrders = 0;

    private BigDecimal totalRevenue = BigDecimal.ZERO;

    private long totalUsers = 0;

    private long newUsers = 0;

    private long totalProductViews = 0;

    private long totalSearches = 0;

    private Instant createdAt;

    private Instant updatedAt;

    public DailySummaryJpaEntity() {}

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public long getTotalOrders() { return totalOrders; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public long getTotalUsers() { return totalUsers; }
    public long getNewUsers() { return newUsers; }
    public long getTotalProductViews() { return totalProductViews; }
    public long getTotalSearches() { return totalSearches; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setDate(LocalDate date) { this.date = date; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
    public void setNewUsers(long newUsers) { this.newUsers = newUsers; }
    public void setTotalProductViews(long totalProductViews) { this.totalProductViews = totalProductViews; }
    public void setTotalSearches(long totalSearches) { this.totalSearches = totalSearches; }
}
