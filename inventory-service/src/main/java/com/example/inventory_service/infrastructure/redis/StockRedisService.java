package com.example.inventory_service.infrastructure.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockRedisService {

    private final StringRedisTemplate redisTemplate;

    private static final String STOCK_KEY_PREFIX = "stock:";

    /**
     * Lua script for atomic stock reservation.
     * Checks if ALL requested products have sufficient stock.
     * If yes, decrements all and returns 1.
     * If no, decrements none and returns 0.
     */
    private static final String RESERVE_STOCK_LUA =
            "local keys = KEYS\n" +
            "local reqQty = ARGV\n" +
            "for i=1, #keys do\n" +
            "    local stockStr = redis.call('GET', keys[i])\n" +
            "    if not stockStr then\n" +
            "        return -1\n" +
            "    end\n" +
            "    if tonumber(stockStr) < tonumber(reqQty[i]) then\n" +
            "        return 0\n" +
            "    end\n" +
            "end\n" +
            "for i=1, #keys do\n" +
            "    redis.call('DECRBY', keys[i], reqQty[i])\n" +
            "end\n" +
            "return 1\n";

    /**
     * @return 1 if success, 0 if insufficient stock, -1 if any key is missing.
     */
    public int reserveStockAtomically(Map<Long, Integer> requestedItems) {
        List<String> keys = new ArrayList<>();
        List<String> args = new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : requestedItems.entrySet()) {
            keys.add(STOCK_KEY_PREFIX + entry.getKey());
            args.add(String.valueOf(entry.getValue()));
        }

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(RESERVE_STOCK_LUA);
        redisScript.setResultType(Long.class);

        Long result = redisTemplate.execute(redisScript, keys, args.toArray(new String[0]));
        
        return result != null ? result.intValue() : 0;
    }

    /**
     * Initializes stock in Redis if it doesn't exist, or updates it.
     */
    public void setStock(Long productId, Integer quantity) {
        redisTemplate.opsForValue().set(STOCK_KEY_PREFIX + productId, String.valueOf(quantity));
    }
    
    /**
     * Rollback stock in Redis (e.g., if DB save fails or order cancelled).
     */
    public void releaseStock(Long productId, Integer quantity) {
        redisTemplate.opsForValue().increment(STOCK_KEY_PREFIX + productId, quantity);
    }
}
