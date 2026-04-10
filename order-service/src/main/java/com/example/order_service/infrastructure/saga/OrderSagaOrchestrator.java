package com.example.order_service.infrastructure.saga;

import com.example.order_service.domain.Order;
import com.example.order_service.domain.OrderItem;
import com.example.order_service.exception.ServiceUnavailableException;
import com.example.order_service.infrastructure.client.CartServiceClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient.ReservationItem;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient.ProductResponse;
import com.example.order_service.infrastructure.client.VoucherServiceClient;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Saga Orchestrator for Order processing.
 * Implements choreography-based saga with compensation.
 *
 * Flow:
 * 1. Create Order (PENDING)
 * 2. Re-verify product prices to prevent price manipulation (fix 9)
 * 3. Reserve Inventory -> INVENTORY_RESERVED; store reservationId on Order (fix 8)
 * 4. Process Payment -> PAYMENT_COMPLETED (simulated)
 * 5. Confirm Order -> CONFIRMED
 *
 * Compensation (on failure):
 * - Release inventory reservation using the stored reservationId (fix 8)
 * - Mark order as FAILED
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderSagaOrchestrator {

    private final OrderRepository orderRepository;
    private final InventoryServiceClient inventoryClient;
    private final CartServiceClient cartClient;
    private final ProductServiceClient productClient;
    private final VoucherServiceClient voucherClient;

    @Transactional
    public Order executeCreateOrderSaga(Order order, String authToken) {

        try {
            log.info("Starting saga for order {}", order.getId());

            // Fix 9: Re-fetch current product prices and compare with the prices already
            // recorded on the order items. If any price has changed since the order was
            // built, abort the saga to prevent price manipulation attacks.
            verifyOrderItemPrices(order);

            // Step 2: Reserve inventory
            List<ReservationItem> items = order.getItems().stream()
                    .map(item -> new ReservationItem(item.getProductId(), item.getQuantity()))
                    .toList();

            // Fix 8: capture the reservationId returned by inventory service and persist it
            // on the Order so that both release and confirm use the exact same ID.
            String reservationId = inventoryClient.reserveStock(order.getId(), items);
            order.setReservationId(reservationId);
            order.markInventoryReserved();
            orderRepository.save(order);
            log.info("Inventory reserved for order {}: reservationId={}", order.getId(), reservationId);

            // Step 3: Process payment (simulated — always succeeds)
            order.markPaymentPending();
            orderRepository.save(order);

            simulatePaymentProcessing(order);

            order.markPaymentCompleted();
            orderRepository.save(order);
            log.info("Payment completed for order {}", order.getId());

            // Step 4: Confirm inventory and mark order confirmed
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

            // Compensation: Release inventory using the stored reservationId (fix 8).
            // The ID is already persisted on the Order, so no ad-hoc "order-<id>" string needed.
            String reservationId = order.getReservationId();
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

        // Fix 8: use the stored reservationId instead of constructing "order-<id>"
        String reservationId = order.getReservationId();
        if (reservationId != null) {
            try {
                inventoryClient.releaseReservation(reservationId);
                log.info("Released reservation {} for cancelled order {}", reservationId, order.getId());
            } catch (Exception e) {
                log.warn("Failed to release inventory for cancelled order {}: {}",
                        order.getId(), e.getMessage());
            }
        }

        // Release voucher if one was applied to this order (saga compensation).
        // Non-blocking: failure must not prevent the cancellation from completing.
        String voucherCode = order.getVoucherCode();
        if (voucherCode != null && !voucherCode.isBlank()) {
            voucherClient.releaseVoucher(voucherCode, order.getId().toString());
        }

        order.markCancelled("Cancelled by user");
        orderRepository.save(order);
        log.info("Order {} cancelled", order.getId());
    }

    /**
     * Fix 9: Re-fetch current prices from the product service and compare them against
     * the unit prices already stored on each order item.
     *
     * <p>If a product has been repriced between cart assembly and order checkout, the saga
     * is aborted with a descriptive error before any inventory is touched.
     */
    private void verifyOrderItemPrices(Order order) {
        for (OrderItem item : order.getItems()) {
            ProductResponse current = productClient.getProduct(item.getProductId())
                    .orElseThrow(() -> new ServiceUnavailableException(
                            "Product " + item.getProductId() + " not found during price verification"));

            BigDecimal recordedPrice = item.getUnitPrice();
            BigDecimal currentPrice = current.price();

            // Use compareTo to avoid scale-difference false positives (e.g. 10.00 vs 10.0)
            if (recordedPrice.compareTo(currentPrice) != 0) {
                log.warn("Price mismatch for product {} on order {}: recorded={}, current={}",
                        item.getProductId(), order.getId(), recordedPrice, currentPrice);
                throw new ServiceUnavailableException(
                        "Price for product '" + current.name() + "' has changed from "
                                + recordedPrice + " to " + currentPrice
                                + ". Please recreate your order with the updated price.");
            }
        }
        log.debug("Price verification passed for order {}", order.getId());
    }

    private void simulatePaymentProcessing(Order order) {
        // In real implementation this would call the payment service
        try {
            Thread.sleep(100); // Simulate processing time
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
