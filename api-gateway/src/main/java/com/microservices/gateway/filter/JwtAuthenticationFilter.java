package com.microservices.gateway.filter;

import com.microservices.gateway.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class JwtAuthenticationFilter extends AbstractGatewayFilterFactory<JwtAuthenticationFilter.Config> {

    @Autowired
    private JwtUtil jwtUtil;

    public JwtAuthenticationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // Check if Authorization header exists
            if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange, "Missing authorization header", HttpStatus.UNAUTHORIZED);
            }

            String authorizationHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

            if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
                return onError(exchange, "Invalid authorization header", HttpStatus.UNAUTHORIZED);
            }

            String token = authorizationHeader.substring(7);

            try {
                if (!jwtUtil.validateToken(token)) {
                    return onError(exchange, "Invalid JWT token", HttpStatus.UNAUTHORIZED);
                }

                // Extract user identity claims
                String username = jwtUtil.extractUsername(token);
                String userId = jwtUtil.extractUserId(token);

                // Extract revocation-relevant claims (may be null for old tokens without these claims)
                String jti = null;
                Integer tokenVersion = null;
                try {
                    jti = jwtUtil.extractJti(token);
                    tokenVersion = jwtUtil.extractTokenVersion(token);
                } catch (Exception e) {
                    log.debug("Token does not carry jti/tokenVersion claims (old format), skipping header forwarding");
                }

                // Build mutated request with user identity and token metadata headers.
                // Downstream services read X-Token-Id and X-Token-Version to perform
                // additional revocation or version checks without re-parsing the JWT.
                ServerHttpRequest.Builder requestBuilder = exchange.getRequest().mutate()
                        .header("X-User-Name", username)
                        .header("X-User-Id", userId);

                if (jti != null) {
                    requestBuilder.header("X-Token-Id", jti);
                }
                if (tokenVersion != null) {
                    requestBuilder.header("X-Token-Version", String.valueOf(tokenVersion));
                }

                ServerHttpRequest modifiedRequest = requestBuilder.build();

                log.debug("JWT validation successful for user: {}", username);

                return chain.filter(exchange.mutate().request(modifiedRequest).build());

            } catch (Exception e) {
                log.error("JWT validation failed", e);
                return onError(exchange, "JWT validation failed: " + e.getMessage(), HttpStatus.UNAUTHORIZED);
            }
        };
    }

    private Mono<Void> onError(ServerWebExchange exchange, String errorMessage, HttpStatus httpStatus) {
        log.error("Authentication error: {}", errorMessage);
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(httpStatus);
        return response.setComplete();
    }

    public static class Config {
        // Configuration properties can be added here if needed
    }
}
