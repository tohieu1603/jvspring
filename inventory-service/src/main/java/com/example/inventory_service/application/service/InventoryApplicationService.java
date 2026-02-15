package com.example.inventory_service.application.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.inventory_service.application.dto.InventoryDTO;
import com.example.inventory_service.application.dto.ReservationRequest;
import com.example.inventory_service.application.dto.ReservationResult;
import com.example.inventory_service.exception.InsufficientStockException;
import com.example.inventory_service.exception.InventoryNotFoundException;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.InventoryJpaEntity;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.InventoryJpaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryApplicationService {

    private final InventoryJpaRepository inventoryRepository;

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

    @Transactional(readOnly = true)
    public boolean checkAvailability(Long productId, Integer quantity) {
        return inventoryRepository.findByProductId(productId)
            .map(inv -> inv.canReserve(quantity))
            .orElse(false);
    }

    /**
     * Reserve stock with retry on optimistic lock failure.
     * This handles race condition when multiple orders try to reserve same stock.
     */
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100, multiplier = 2)
    )
    public ReservationResult reserveStock(ReservationRequest request) {
        log.info("Reserving stock for order: {}", request.getOrderId());

        List<InventoryJpaEntity> inventories = inventoryRepository
            .findByProductIdInWithLock(request.getItems().keySet().stream().toList());

        Map<Long, Integer> requestedQty = request.getItems();
        Map<Long, InventoryJpaEntity> inventoryMap = inventories.stream()
            .collect(Collectors.toMap(InventoryJpaEntity::getProductId, i -> i));

        // Validate all items available
        for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
            InventoryJpaEntity inv = inventoryMap.get(entry.getKey());
            if (inv == null) {
                throw new InventoryNotFoundException(entry.getKey());
            }
            if (!inv.canReserve(entry.getValue())) {
                throw new InsufficientStockException(entry.getKey(), inv.getAvailableQuantity(), entry.getValue());
            }
        }

        // Reserve all items
        for (Map.Entry<Long, Integer> entry : requestedQty.entrySet()) {
            InventoryJpaEntity inv = inventoryMap.get(entry.getKey());
            inv.reserve(entry.getValue());
            inventoryRepository.save(inv);
        }

        log.info("Stock reserved successfully for order: {}", request.getOrderId());
        return ReservationResult.success(request.getOrderId());
    }

    /**
     * Release reservation (order cancelled/failed)
     */
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void releaseReservation(String orderId, Map<Long, Integer> items) {
        log.info("Releasing reservation for order: {}", orderId);

        List<InventoryJpaEntity> inventories = inventoryRepository
            .findByProductIdIn(items.keySet().stream().toList());

        for (InventoryJpaEntity inv : inventories) {
            Integer qty = items.get(inv.getProductId());
            if (qty != null) {
                inv.releaseReservation(qty);
                inventoryRepository.save(inv);
            }
        }
    }

    /**
     * Confirm reservation (order completed) - deduct actual stock
     */
    @Transactional
    @Retryable(
        retryFor = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public void confirmReservation(String orderId, Map<Long, Integer> items) {
        log.info("Confirming reservation for order: {}", orderId);

        List<InventoryJpaEntity> inventories = inventoryRepository
            .findByProductIdIn(items.keySet().stream().toList());

        for (InventoryJpaEntity inv : inventories) {
            Integer qty = items.get(inv.getProductId());
            if (qty != null) {
                inv.confirmReservation(qty);
                inventoryRepository.save(inv);
            }
        }
    }

    /**
     * Add stock (restock)
     */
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
        return toDTO(inventoryRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<InventoryDTO> getLowStockItems() {
        return inventoryRepository.findLowStockItems().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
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
