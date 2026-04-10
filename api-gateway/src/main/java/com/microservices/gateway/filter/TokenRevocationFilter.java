package com.microservices.gateway.filter;

import com.microservices.gateway.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Global filter that checks whether an incoming JWT has been revoked.
 *
 * <p>Revocation is stored in Redis under the key pattern {@code "blacklist:{jti}"}.
 * The filter extracts the {@code jti} claim from the Bearer token and performs a
 * non-blocking {@code EXISTS} check against Redis before forwarding the request.</p>
 *
 * <p><strong>Fail-open policy:</strong> If Redis is unavailable the request is allowed
 * through with a warning log. Access tokens now have a 15-minute TTL, so the worst-case
 * exposure window for a revoked token when Redis is down is bounded to 15 minutes.
 * Blocking all traffic on a Redis outage would cause a full service outage.</p>
 *
 * <p>This filter runs after {@link LoggingFilter} (HIGHEST_PRECEDENCE) and before the
 * per-route {@link JwtAuthenticationFilter}. Ordering is {@code -1} so it sits just
 * below the logging filter.</p>
 */
@Slf4j
@Component
public class TokenRevocationFilter implements GlobalFilter, Ordered {

    /**
     * Redis key prefix used by auth-service when blacklisting a token on logout.
     * Must stay in sync with the pattern written by auth-service.
     */
    private static final String BLACKLIST_KEY_PREFIX = "blacklist:";

    /**
     * Filter order: runs after LoggingFilter (HIGHEST_PRECEDENCE = Integer.MIN_VALUE)
     * but before route-level filters. Value -1 keeps it early in the chain.
     */
    private static final int FILTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 1;

    private final ReactiveStringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;

    public TokenRevocationFilter(ReactiveStringRedisTemplate redisTemplate, JwtUtil jwtUtil) {
        this.redisTemplate = redisTemplate;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String token = extractBearerToken(exchange.getRequest());

        // No Bearer token present — let downstream route filters handle auth (or pass through public routes)
        if (token == null) {
            return chain.filter(exchange);
        }

        String jti;
        try {
            jti = jwtUtil.extractJti(token);
        } catch (Exception e) {
            // Token is malformed or uses an old format without jti; signature validation
            // is handled by JwtAuthenticationFilter, so just pass through here.
            log.debug("Could not extract jti from token (old format or malformed); skipping revocation check");
            return chain.filter(exchange);
        }

        // Old tokens issued before jti was added — no blacklist entry possible, allow
        if (jti == null) {
            return chain.filter(exchange);
        }

        String blacklistKey = BLACKLIST_KEY_PREFIX + jti;

        return redisTemplate.hasKey(blacklistKey)
                // Treat a missing Redis reply the same as "not revoked"
                .defaultIfEmpty(false)
                // Fail-open: if Redis is down, allow request and log a warning
                .onErrorResume(ex -> {
                    log.warn("Redis unavailable during revocation check for jti={}; allowing request (fail-open). Error: {}",
                            jti, ex.getMessage());
                    return Mono.just(false);
                })
                .flatMap(revoked -> {
                    if (Boolean.TRUE.equals(revoked)) {
                        log.warn("Rejected revoked token jti={}", jti);
                        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                        return exchange.getResponse().setComplete();
                    }
                    return chain.filter(exchange);
                });
    }

    @Override
    public int getOrder() {
        return FILTER_ORDER;
    }

    /**
     * Extracts the raw JWT string from the {@code Authorization: Bearer <token>} header.
     *
     * @return the token string, or {@code null} if the header is absent or malformed
     */
    private String extractBearerToken(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
