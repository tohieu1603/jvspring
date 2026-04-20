package com.example.auth_service.infrastructure.persistence.jpa.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.auth_service.infrastructure.persistence.jpa.entity.RefreshTokenJpaEntity;

@Repository
public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, Long> {

    Optional<RefreshTokenJpaEntity> findByToken(String token);

    List<RefreshTokenJpaEntity> findByUserId(Long userId);

    @Query("SELECT t FROM RefreshTokenJpaEntity t WHERE t.user.id = :userId AND t.revoked = false AND t.expiryDate > :now")
    List<RefreshTokenJpaEntity> findValidTokensByUserId(@Param("userId") Long userId, @Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM RefreshTokenJpaEntity t WHERE t.expiryDate < :now")
    int deleteExpiredTokens(@Param("now") Instant now);

    @Modifying
    @Query("UPDATE RefreshTokenJpaEntity t SET t.revoked = true, t.revokedAt = :now WHERE t.user.id = :userId AND t.revoked = false")
    void revokeAllTokensForUser(@Param("userId") Long userId, @Param("now") Instant now);

    void deleteByUserId(Long userId);

    List<RefreshTokenJpaEntity> findByFamily(String family);
}
