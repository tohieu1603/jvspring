package com.example.recommendation_service.repository;

import com.example.recommendation_service.entity.UserActivityJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserActivityRepository extends JpaRepository<UserActivityJpaEntity, Long> {

    List<UserActivityJpaEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<UserActivityJpaEntity> findByUserIdAndActivityType(Long userId, String activityType);
}
