package com.example.order_service.infrastructure.saga;

import com.example.order_service.domain.Order;
import com.example.order_service.domain.OrderItem;
import com.example.order_service.infrastructure.client.CartServiceClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient.ReservationItem;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Saga Orchestrator for Order processing.
 * Implements choreography-based saga with compensation.
 *
 * Flow:
 * 1. Create Order (PENDING)
 * 2. Reserve Inventory -> INVENTORY_RESERVED
 * 3. Process Payment -> PAYMENT_COMPLETED (simulated)
 * 4. Confirm Order -> CONFIRMED
 *
 * Compensation (on failure):
 * - Release inventory reservation
 * - Mark order as FAILED
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderSagaOrchestrator {

    private final OrderRepository orderRepository;
    private final InventoryServiceClient inventoryClient;
    private final CartServiceClient cartClient;

    @Transactional
    public Order executeCreateOrderSaga(Order order, String authToken) {
        String reservationId = null;

        try {
            // Step 1: Order already created in PENDING state
            log.info("Starting saga for order {}", order.getId());

            // Step 2: Reserve inventory
            List<ReservationItem> items = order.getItems().stream()
                    .map(item -> new ReservationItem(item.getProductId(), item.getQuantity()))
                    .toList();

            reservationId = inventoryClient.reserveStock(order.getId(), items);
            order.markInventoryReserved();
            orderRepository.save(order);
            log.info("Inventory reserved for order {}: {}", order.getId(), reservationId);

            // Step 3: Process payment (simulated - always succeeds)
            order.markPaymentPending();
            orderRepository.save(order);

            // Simulate payment processing
            simulatePaymentProcessing(order);

            order.markPaymentCompleted();
            orderRepository.save(order);
            log.info("Payment completed for order {}", order.getId());

            // Step 4: Confirm inventory and order
            inventoryClient.confirmReservation(reservationId);
            order.markConfirmed();
            orderRepository.save(order);
            log.info("Order {} confirmed", order.getId());

            // Step 5: Clear cart (non-critical)
            try {
                cartClient.clearCart(order.getUserId(), authToken);
            } catch (Exception e) {
                log.warn("Failed to clear cart for user {}: {}", order.getUserId(), e.getMessage());
            }

            return order;

        } catch (Exception e) {
            log.error("Saga failed for order {}: {}", order.getId(), e.getMessage());

            // Compensation: Release inventory
            if (reservationId != null) {
                try {
                    inventoryClient.releaseReservation(reservationId);
                    log.info("Released reservation {} for failed order {}", reservationId, order.getId());
                } catch (Exception ce) {
                    log.error("Failed to release reservation {}: {}", reservationId, ce.getMessage());
                }
            }

            // Mark order as failed
            order.markFailed(e.getMessage());
            orderRepository.save(order);

            throw e;
        }
    }

    @Transactional
    public void executeCancelOrderSaga(Order order) {
        log.info("Executing cancel saga for order {}", order.getId());

        // If inventory was reserved, release it
        if (order.getStatus().ordinal() >= 1) { // INVENTORY_RESERVED or later
            List<ReservationItem> items = order.getItems().stream()
                    .map(item -> new ReservationItem(item.getProductId(), item.getQuantity()))
                    .toList();

            try {
                // Use order ID as reservation reference
                inventoryClient.releaseReservation("order-" + order.getId());
            } catch (Exception e) {
                log.warn("Failed to release inventory for cancelled order {}: {}",
                        order.getId(), e.getMessage());
            }
        }

        order.markCancelled("Cancelled by user");
        orderRepository.save(order);
        log.info("Order {} cancelled", order.getId());
    }

    private void simulatePaymentProcessing(Order order) {
        // In real implementation, this would call payment service
        try {
            Thread.sleep(100); // Simulate processing time
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
