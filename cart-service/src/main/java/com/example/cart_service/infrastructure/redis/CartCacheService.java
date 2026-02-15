package com.example.cart_service.infrastructure.redis;

import com.example.cart_service.application.dto.CartDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartCacheService {

    private static final String CART_KEY_PREFIX = "cart:user:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${cart.ttl-hours:24}")
    private int ttlHours;

    public void cacheCart(Long userId, CartDTO cart) {
        try {
            String key = buildKey(userId);
            String json = objectMapper.writeValueAsString(cart);
            redisTemplate.opsForValue().set(key, json, Duration.ofHours(ttlHours));
            log.debug("Cached cart for user {}", userId);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize cart for caching: {}", e.getMessage());
        }
    }

    public Optional<CartDTO> getCachedCart(Long userId) {
        try {
            String key = buildKey(userId);
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                CartDTO cart = objectMapper.readValue(json, CartDTO.class);
                log.debug("Cache hit for user {} cart", userId);
                return Optional.of(cart);
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize cached cart: {}", e.getMessage());
        }
        log.debug("Cache miss for user {} cart", userId);
        return Optional.empty();
    }

    public void invalidateCart(Long userId) {
        String key = buildKey(userId);
        redisTemplate.delete(key);
        log.debug("Invalidated cart cache for user {}", userId);
    }

    private String buildKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }
}
