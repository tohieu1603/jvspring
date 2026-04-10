package com.example.inventory_service.application.service;

import com.example.inventory_service.application.dto.InventoryDTO;
import com.example.inventory_service.application.dto.ReservationRequest;
import com.example.inventory_service.application.dto.ReservationResult;
import com.example.inventory_service.exception.InsufficientStockException;
import com.example.inventory_service.exception.InventoryNotFoundException;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.InventoryJpaEntity;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.StockReservationRecord;
import com.example.inventory_service.infrastructure.persistence.jpa.entity.StockReservationRecord.ReservationStatus;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.InventoryJpaRepository;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.StockReservationRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryApplicationServiceTest {

    @Mock
    private InventoryJpaRepository inventoryRepository;

    @Mock
    private StockReservationRecordRepository reservationRecordRepository;

    @InjectMocks
    private InventoryApplicationService service;

    private InventoryJpaEntity buildEntity(Long productId, String sku, int qty, int reserved) {
        return InventoryJpaEntity.builder()
                .id(productId)
                .productId(productId)
                .sku(sku)
                .quantity(qty)
                .reservedQuantity(reserved)
                .minStockLevel(10)
                .version(0L)
                .build();
    }

    // -------------------------------------------------------------------------
    // create()
    // -------------------------------------------------------------------------

    @Test
    void testCreateInventory() {
        InventoryJpaEntity saved = buildEntity(1L, "SKU-001", 100, 0);
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(saved);

        InventoryDTO result = service.create(1L, "SKU-001", 100, 10);

        assertThat(result.getProductId()).isEqualTo(1L);
        assertThat(result.getSku()).isEqualTo("SKU-001");
        assertThat(result.getQuantity()).isEqualTo(100);
        assertThat(result.getReservedQuantity()).isEqualTo(0);
        verify(inventoryRepository, times(1)).save(any(InventoryJpaEntity.class));
    }

    // -------------------------------------------------------------------------
    // checkAvailability()
    // -------------------------------------------------------------------------

    @Test
    void testCheckAvailabilityTrue() {
        // quantity=100, reserved=20 => available=80 >= requested=50
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 100, 20);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(entity));

        boolean available = service.checkAvailability(1L, 50);

        assertThat(available).isTrue();
    }

    @Test
    void testCheckAvailabilityFalse() {
        // quantity=30, reserved=20 => available=10 < requested=50
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 30, 20);
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(entity));

        boolean available = service.checkAvailability(1L, 50);

        assertThat(available).isFalse();
    }

    @Test
    void testCheckAvailabilityProductNotFound() {
        when(inventoryRepository.findByProductId(99L)).thenReturn(Optional.empty());

        boolean available = service.checkAvailability(99L, 1);

        assertThat(available).isFalse();
    }

    // -------------------------------------------------------------------------
    // reserveStock()
    // -------------------------------------------------------------------------

    @Test
    void testReserveStockSuccess() {
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 100, 0);
        // No existing reservation -> proceed with reserve
        when(reservationRecordRepository.findByOrderId("ORD-001")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdInWithLock(List.of(1L)))
                .thenReturn(List.of(entity));
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(entity);
        when(reservationRecordRepository.save(any(StockReservationRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-001")
                .items(Map.of(1L, 10))
                .build();

        ReservationResult result = service.reserveStock(request);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getOrderId()).isEqualTo("ORD-001");
        // reserved quantity should have been incremented on the entity
        assertThat(entity.getReservedQuantity()).isEqualTo(10);
        verify(inventoryRepository, times(1)).save(entity);
        verify(reservationRecordRepository, times(1)).save(any(StockReservationRecord.class));
    }

    @Test
    void testReserveStockIdempotent() {
        // Same orderId already has an ACTIVE reservation -> return existing without re-reserving
        StockReservationRecord existing = StockReservationRecord.builder()
                .orderId("ORD-DUP")
                .items(Map.of(1L, 5))
                .status(ReservationStatus.ACTIVE)
                .build();
        when(reservationRecordRepository.findByOrderId("ORD-DUP")).thenReturn(Optional.of(existing));

        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-DUP")
                .items(Map.of(1L, 5))
                .build();

        ReservationResult result = service.reserveStock(request);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getOrderId()).isEqualTo("ORD-DUP");
        // No stock mutation should have occurred
        verify(inventoryRepository, never()).findByProductIdInWithLock(any());
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void testReserveStockEmptyItemsThrows() {
        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-EMPTY")
                .items(Map.of())
                .build();

        assertThatThrownBy(() -> service.reserveStock(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be empty");
    }

    @Test
    void testReserveStockZeroQuantityThrows() {
        // Quantity = 0 is rejected before idempotency check, so no repository stub needed
        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-ZERO")
                .items(Map.of(1L, 0))
                .build();

        assertThatThrownBy(() -> service.reserveStock(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void testReserveStockInsufficientStock() {
        // available = 5, requested = 20
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 10, 5);
        when(reservationRecordRepository.findByOrderId("ORD-002")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdInWithLock(List.of(1L)))
                .thenReturn(List.of(entity));

        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-002")
                .items(Map.of(1L, 20))
                .build();

        assertThrows(InsufficientStockException.class, () -> service.reserveStock(request));

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    void testReserveStockProductNotFound() {
        when(reservationRecordRepository.findByOrderId("ORD-003")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdInWithLock(List.of(99L)))
                .thenReturn(List.of()); // empty — product missing

        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-003")
                .items(Map.of(99L, 5))
                .build();

        assertThrows(InventoryNotFoundException.class, () -> service.reserveStock(request));

        verify(inventoryRepository, never()).save(any());
    }

    // -------------------------------------------------------------------------
    // releaseReservation()
    // -------------------------------------------------------------------------

    @Test
    void testReleaseStock() {
        // Start with reservedQty=20; releasing 10 should leave 10
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 100, 20);
        when(reservationRecordRepository.findByOrderId("ORD-001")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdIn(List.of(1L)))
                .thenReturn(List.of(entity));
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(entity);

        service.releaseReservation("ORD-001", Map.of(1L, 10));

        assertThat(entity.getReservedQuantity()).isEqualTo(10);
        verify(inventoryRepository, times(1)).save(entity);
    }

    @Test
    void testReleaseStockDoesNotGoBelowZero() {
        // Only 5 reserved, releasing 20 should floor at 0
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 100, 5);
        when(reservationRecordRepository.findByOrderId("ORD-001")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdIn(List.of(1L)))
                .thenReturn(List.of(entity));
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(entity);

        service.releaseReservation("ORD-001", Map.of(1L, 20));

        assertThat(entity.getReservedQuantity()).isZero();
    }

    @Test
    void testReleaseStockResolvesItemsFromRecord() {
        // gRPC path: caller passes empty map, items come from persisted record
        InventoryJpaEntity entity = buildEntity(1L, "SKU-001", 100, 15);
        StockReservationRecord record = StockReservationRecord.builder()
                .orderId("ORD-RLS")
                .items(Map.of(1L, 15))
                .status(ReservationStatus.ACTIVE)
                .build();
        when(reservationRecordRepository.findByOrderId("ORD-RLS")).thenReturn(Optional.of(record));
        when(inventoryRepository.findByProductIdIn(List.of(1L))).thenReturn(List.of(entity));
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(entity);
        when(reservationRecordRepository.save(any(StockReservationRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.releaseReservation("ORD-RLS", Map.of()); // empty items map

        assertThat(entity.getReservedQuantity()).isZero();
        assertThat(record.getStatus()).isEqualTo(ReservationStatus.RELEASED);
    }

    // -------------------------------------------------------------------------
    // testConcurrentReserve — verify PESSIMISTIC_WRITE lock path is used
    // -------------------------------------------------------------------------

    @Test
    void testConcurrentReserveUsesPessimisticWriteLock() {
        // The service calls findByProductIdInWithLock (not findByProductIdIn) when reserving.
        InventoryJpaEntity entity = buildEntity(2L, "SKU-002", 200, 0);
        when(reservationRecordRepository.findByOrderId("ORD-CONCURRENT")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdInWithLock(List.of(2L)))
                .thenReturn(List.of(entity));
        when(inventoryRepository.save(any(InventoryJpaEntity.class))).thenReturn(entity);
        when(reservationRecordRepository.save(any(StockReservationRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReservationRequest request = ReservationRequest.builder()
                .orderId("ORD-CONCURRENT")
                .items(Map.of(2L, 5))
                .build();

        ReservationResult result = service.reserveStock(request);

        assertThat(result.isSuccess()).isTrue();
        // Locked path was used
        verify(inventoryRepository, times(1)).findByProductIdInWithLock(List.of(2L));
        // Non-locking path was NOT used for reserve
        verify(inventoryRepository, never()).findByProductIdIn(any());
    }
}
