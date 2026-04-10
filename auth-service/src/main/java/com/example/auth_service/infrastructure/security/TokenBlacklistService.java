package com.example.auth_service.infrastructure.security;

import com.example.auth_service.infrastructure.persistence.jpa.entity.TokenRevocationJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.TokenRevocationJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Hybrid token blacklist: Redis (fast path) with DB (persistent fallback).
 *
 * Revocation flow:
 *  1. Write to Redis with TTL = remaining token lifetime  (best-effort, non-fatal on failure)
 *  2. Always write to DB as durable backup
 *
 * Check flow:
 *  1. Redis hit → immediately revoked
 *  2. Redis unavailable → fall back to DB
 *  3. Neither contains the jti → not revoked
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    /** Redis key prefix for blacklisted token IDs. */
    private static final String BLACKLIST_PREFIX = "blacklist:";

    private final StringRedisTemplate redisTemplate;
    private final TokenRevocationJpaRepository tokenRevocationRepository;

    /**
     * Revoke a single access token identified by its JWT jti claim.
     *
     * @param tokenId  JWT jti claim (UUID)
     * @param userId   owner of the token
     * @param expiresAt original token expiry (used to compute Redis TTL and for cleanup)
     * @param reason   LOGOUT | ADMIN_REVOKE | SECURITY_BREACH | PASSWORD_CHANGE
     */
    @Transactional
    public void revokeToken(String tokenId, Long userId, Instant expiresAt, String reason) {
        // Layer 1: Write to Redis with TTL equal to the remaining token lifetime.
        // A failure here is non-fatal; DB is the source of truth.
        long ttlSeconds = Duration.between(Instant.now(), expiresAt).getSeconds();
        if (ttlSeconds > 0) {
            try {
                redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + tokenId,
                    reason,
                    Duration.ofSeconds(ttlSeconds)
                );
            } catch (Exception e) {
                log.warn("Redis unavailable for blacklist write, DB-only fallback: {}", e.getMessage());
            }
        }

        // Layer 2: Always persist to DB as durable backup.
        tokenRevocationRepository.save(
            new TokenRevocationJpaEntity(tokenId, userId, Instant.now(), expiresAt, reason)
        );
    }

    /**
     * Check whether a token is blacklisted.
     * Redis is the fast path; DB is the fallback when Redis is unavailable.
     *
     * @param tokenId JWT jti claim
     * @return true if the token has been revoked
     */
    public boolean isTokenRevoked(String tokenId) {
        // Fast path: Redis
        try {
            Boolean exists = redisTemplate.hasKey(BLACKLIST_PREFIX + tokenId);
            if (Boolean.TRUE.equals(exists)) {
                return true;
            }
            // Redis is up but key absent → not revoked
            return false;
        } catch (Exception e) {
            log.warn("Redis unavailable for blacklist check, falling back to DB: {}", e.getMessage());
            // Slow path: DB
            return tokenRevocationRepository.existsByTokenId(tokenId);
        }
    }

    /**
     * On startup, populate Redis from active DB entries so a fresh Redis instance
     * does not bypass revocations that were persisted before the restart.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpRedisFromDb() {
        try {
            List<TokenRevocationJpaEntity> active =
                tokenRevocationRepository.findAllByExpiresAtAfter(Instant.now());

            for (TokenRevocationJpaEntity entry : active) {
                long ttl = Duration.between(Instant.now(), entry.getExpiresAt()).getSeconds();
                if (ttl > 0) {
                    redisTemplate.opsForValue().set(
                        BLACKLIST_PREFIX + entry.getTokenId(),
                        entry.getReason(),
                        Duration.ofSeconds(ttl)
                    );
                }
            }
            log.info("Warmed up Redis blacklist with {} active revocations", active.size());
        } catch (Exception e) {
            // Non-fatal: service still works via DB fallback
            log.warn("Could not warm up Redis blacklist on startup: {}", e.getMessage());
        }
    }

    /**
     * Hourly cleanup: remove DB rows for tokens that have expired naturally.
     * Redis entries self-expire via their TTL; only DB needs explicit cleanup.
     */
    @Scheduled(fixedRate = 3_600_000) // every hour
    @Transactional
    public void cleanupExpiredRevocations() {
        tokenRevocationRepository.deleteByExpiresAtBefore(Instant.now());
        log.debug("Cleaned up expired token revocation entries from DB");
    }
}
