package com.example.analytics_service.repository;

import com.example.analytics_service.entity.DailySummaryJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailySummaryJpaRepository extends JpaRepository<DailySummaryJpaEntity, Long> {

    Optional<DailySummaryJpaEntity> findByDate(LocalDate date);
}
