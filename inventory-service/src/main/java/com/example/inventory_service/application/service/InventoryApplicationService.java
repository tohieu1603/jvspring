package com.example.inventory_service.application.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.inventory_service.application.dto.InventoryDTO;
import com.example.inventory_service.application.dto.ReservationRequest;
import com.example.inventory_service.application.dto.ReservationResult;
import com.example.inventory_service.application.event.LowStockEvent;
import com.example.inventory_service.exception.InsufficientStockException;
import com.example.inventory_service.exception.InventoryNotFoundException;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.InventoryJpaEntity;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.StockReservationRecord;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.StockReservationRecord.ReservationStatus;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.InventoryJpaRepository;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.StockReservationRecordRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryApplicationService {

    private final InventoryJpaRepository inventoryRepository;
    private final StockReservationRecordRepository reservationRecordRepository;
    private final com.example.inventory_service.infrastructure.redis.StockRedisService stockRedisService;

    @Transactional
    public InventoryDTO create(Long productId, String sku, Integer quantity, Integer minStockLevel) {
        InventoryJpaEntity entity = InventoryJpaEntity.builder()
            .productId(productId)
            .sku(sku)
            .quantity(quantity)
            .reservedQuantity(0)
            .minStockLevel(minStockLevel != null ? minStockLevel : 10)
            .build();

        return toDTO(inventoryRepository.save(entity));
    }

    @Cacheable(value = "inventory", key = "#productId")
    @Transactional(readOnly = true)
    public InventoryDTO getByProductId(Long productId) {
        return inventoryRepository.findByProductId(productId)
            .map(this::toDTO)
            .orElseThrow(() -> new InventoryNotFoundException(productId));
    }

    @Transactional(readOnly = true)
    public InventoryDTO getBySku(String sku) {
        return inventoryRepository.findBySku(sku)
            .map(this::toDTO)
            .orElseThrow(() -> new InventoryNotFoundException("SKU: " + sku));
    }

    @Transactional(readOnly = true)
    public List<InventoryDTO> getByProductIds(List<Long> productIds) {
        return inventoryRepository.findByProductIdIn(productIds).stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Cacheable(value = "stock-availability", key = "#productId + ':' + #quantity")
    @Transactional(readOnly = true)
    public boolean checkAvailability(Long productId, Integer quantity) {
        return inventoryRepository.findByProductId(productId)
            .map(inv -> inv.canReserve(quantity))
            .orElse(false);
    }

    /**
     * Reserve stock with retry on optimistic lock failure.
     * Idempotent: if the same orderId already has an ACTIVE reservation, returns
     * the existing result without re-reserving stock.
     * Validates: items map not empty; all quantities > 0.
     * Side-effect: publishes a low-stock warning log if available qty drops to minStockLevel.
     */
    @CacheEvict(value = {"inventory", "stock-availability"}, allEntries = true)
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public ReservationResult reserveStock(ReservationRequest request) {
        log.info("Reserving stock for order: {}", request.getOrderId());

        // --- Validate items map not empty ---
        Map<Long, Integer> requestedQty = request.getItems();
        if (requestedQty == null || requestedQty.isEmpty()) {
            throw new IllegalArgumentException("Reservation items must not be empty");
        }

        // --- Validate all quantities are positive ---
        for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
            if (entry.getValue() == null || entry.getValue() <= 0) {
                throw new IllegalArgumentException(
                    String.format("Quantity for product %d must be positive, got: %s",
                        entry.getKey(), entry.getValue()));
            }
        }

        // --- Idempotency: return existing reservation if already active ---
        return reservationRecordRepository.findByOrderId(request.getOrderId())
            .map(existing -> {
                log.info("Idempotent reserveStock: orderId={} already has status={}",
                    request.getOrderId(), existing.getStatus());
                return ReservationResult.success(existing.getOrderId());
            })
            .orElseGet(() -> doReserve(request.getOrderId(), requestedQty));
    }

    /** Performs the actual reservation after idempotency check passes. */
    private ReservationResult doReserve(String orderId, Map<Long, Integer> requestedQty) {
        // Attempt atomic reservation via Redis Lua script first
        int redisResult = stockRedisService.reserveStockAtomically(requestedQty);
        
        if (redisResult == -1) {
            log.info("Redis cache miss for one or more items in order {}. Loading from DB...", orderId);
            // Cache miss: Load from DB with pessimistic lock to prevent concurrent cache population race
            List<InventoryJpaEntity> inventories = inventoryRepository
                .findByProductIdInWithLock(requestedQty.keySet().stream().toList());
                
            for (InventoryJpaEntity inv : inventories) {
                stockRedisService.setStock(inv.getProductId(), inv.getAvailableQuantity());
            }
            
            // Retry atomic reservation after cache population
            redisResult = stockRedisService.reserveStockAtomically(requestedQty);
        }

        if (redisResult == 0) {
            throw new InsufficientStockException("Insufficient stock for one or more items in order " + orderId);
        }

        try {
            List<InventoryJpaEntity> inventories = inventoryRepository
                .findByProductIdIn(requestedQty.keySet().stream().toList());

            Map<Long, InventoryJpaEntity> inventoryMap = inventories.stream()
                .collect(Collectors.toMap(InventoryJpaEntity::getProductId, i -> i));

            // Validate all products exist
            for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
                InventoryJpaEntity inv = inventoryMap.get(entry.getKey());
                if (inv == null) {
                    throw new InventoryNotFoundException(entry.getKey());
                }
            }

        // Reserve all items and check for low-stock condition after each update
        for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
            InventoryJpaEntity inv = inventoryMap.get(entry.getKey());
            inv.reserve(entry.getValue());
            inventoryRepository.save(inv);
            publishLowStockEventIfNeeded(inv);
        }

        // Persist reservation record for idempotency and gRPC release/confirm lookup
        StockReservationRecord record = StockReservationRecord.builder()
            .orderId(orderId)
            .items(requestedQty)
            .status(ReservationStatus.ACTIVE)
            .build();
        reservationRecordRepository.save(record);

        log.info("Stock reserved successfully for order: {}", orderId);
        return ReservationResult.success(orderId);
        } catch (Exception e) {
            // Rollback Redis stock if DB persistence fails
            for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
                stockRedisService.releaseStock(entry.getKey(), entry.getValue());
            }
            throw e;
        }
    }

    /**
     * Release reservation (order cancelled / saga compensation).
     * Idempotent: if the reservation is already RELEASED, logs and returns without error.
     * If items map is empty (e.g. gRPC caller only has orderId), looks up items from
     * the persisted reservation record.
     */
    @CacheEvict(value = {"inventory", "stock-availability"}, allEntries = true)
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void releaseReservation(String orderId, Map<Long, Integer> items) {
        log.info("Releasing reservation for order: {}", orderId);

        // Resolve items from persisted record when caller passes empty map (e.g. gRPC)
        Map<Long, Integer> resolvedItems = resolveItems(orderId, items, "release");
        if (resolvedItems.isEmpty()) {
            log.warn("releaseReservation: no items found for orderId={}, skipping", orderId);
            return;
        }

        // Idempotency: skip if already released or confirmed
        reservationRecordRepository.findByOrderId(orderId).ifPresent(record -> {
            if (record.getStatus() != ReservationStatus.ACTIVE) {
                log.info("releaseReservation: orderId={} already in status={}, skipping stock update",
                    orderId, record.getStatus());
                return;
            }
            // Update status before touching inventory to signal completion
            record.setStatus(ReservationStatus.RELEASED);
            reservationRecordRepository.save(record);
        });

        List<InventoryJpaEntity> inventories = inventoryRepository
            .findByProductIdIn(resolvedItems.keySet().stream().toList());

        for (InventoryJpaEntity inv : inventories) {
            Integer qty = resolvedItems.get(inv.getProductId());
            if (qty != null) {
                inv.releaseReservation(qty);
                inventoryRepository.save(inv);
                // Also release stock in Redis
                stockRedisService.releaseStock(inv.getProductId(), qty);
            }
        }
    }

    /**
     * Confirm reservation (order completed) - deduct actual stock.
     * Idempotent: if the reservation is already CONFIRMED, logs and returns without error.
     * If items map is empty (e.g. gRPC caller only has orderId), looks up items from
     * the persisted reservation record.
     */
    @CacheEvict(value = {"inventory", "stock-availability"}, allEntries = true)
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void confirmReservation(String orderId, Map<Long, Integer> items) {
        log.info("Confirming reservation for order: {}", orderId);

        // Resolve items from persisted record when caller passes empty map (e.g. gRPC)
        Map<Long, Integer> resolvedItems = resolveItems(orderId, items, "confirm");
        if (resolvedItems.isEmpty()) {
            log.warn("confirmReservation: no items found for orderId={}, skipping", orderId);
            return;
        }

        // Idempotency: skip if already confirmed
        reservationRecordRepository.findByOrderId(orderId).ifPresent(record -> {
            if (record.getStatus() != ReservationStatus.ACTIVE) {
                log.info("confirmReservation: orderId={} already in status={}, skipping stock update",
                    orderId, record.getStatus());
                return;
            }
            record.setStatus(ReservationStatus.CONFIRMED);
            reservationRecordRepository.save(record);
        });

        List<InventoryJpaEntity> inventories = inventoryRepository
            .findByProductIdIn(resolvedItems.keySet().stream().toList());

        for (InventoryJpaEntity inv : inventories) {
            Integer qty = resolvedItems.get(inv.getProductId());
            if (qty != null) {
                inv.confirmReservation(qty);
                inventoryRepository.save(inv);
                publishLowStockEventIfNeeded(inv);
            }
        }
    }

    /**
     * Add stock (restock).
     */
    @CacheEvict(value = {"inventory", "stock-availability"}, allEntries = true)
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public InventoryDTO addStock(Long productId, Integer quantity) {
        InventoryJpaEntity entity = inventoryRepository.findByProductId(productId)
            .orElseThrow(() -> new InventoryNotFoundException(productId));

        entity.addStock(quantity);
        InventoryJpaEntity saved = inventoryRepository.save(entity);
        
        // Sync to Redis
        stockRedisService.setStock(productId, saved.getAvailableQuantity());
        
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<InventoryDTO> getLowStockItems() {
        return inventoryRepository.findLowStockItems().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Resolves the items map to use for release/confirm operations.
     * When the caller passes an empty map (typical for gRPC which only sends orderId),
     * the items are looked up from the persisted reservation record.
     */
    private Map<Long, Integer> resolveItems(String orderId, Map<Long, Integer> callerItems, String operation) {
        if (callerItems != null && !callerItems.isEmpty()) {
            return callerItems;
        }
        return reservationRecordRepository.findByOrderId(orderId)
            .map(record -> {
                log.debug("{}: resolved {} items from persisted record for orderId={}",
                    operation, record.getItems().size(), orderId);
                return record.getItems();
            })
            .orElse(Map.of());
    }

    /**
     * Emits a low-stock warning if the entity's available quantity is at or below
     * its configured minimum stock level. Uses structured logging as the event bus;
     * can be replaced with a real event publisher (e.g. ApplicationEventPublisher)
     * when downstream consumers are available.
     */
    private void publishLowStockEventIfNeeded(InventoryJpaEntity inv) {
        if (inv.isLowStock()) {
            LowStockEvent event = LowStockEvent.builder()
                .productId(inv.getProductId())
                .sku(inv.getSku())
                .availableQuantity(inv.getAvailableQuantity())
                .minStockLevel(inv.getMinStockLevel())
                .occurredAt(Instant.now())
                .build();
            log.warn("[LOW-STOCK] productId={} sku={} available={} threshold={}",
                event.getProductId(), event.getSku(),
                event.getAvailableQuantity(), event.getMinStockLevel());
        }
    }

    private InventoryDTO toDTO(InventoryJpaEntity entity) {
        return InventoryDTO.builder()
            .id(entity.getId())
            .productId(entity.getProductId())
            .sku(entity.getSku())
            .quantity(entity.getQuantity())
            .reservedQuantity(entity.getReservedQuantity())
            .availableQuantity(entity.getAvailableQuantity())
            .minStockLevel(entity.getMinStockLevel())
            .lowStock(entity.isLowStock())
            .lastUpdated(entity.getLastUpdated())
            .version(entity.getVersion())
            .build();
    }
}
