package com.example.order_service.infrastructure.saga;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.valueobject.ReservationId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.ServiceUnavailableException;
import com.example.order_service.infrastructure.client.CartGrpcClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient;
import com.example.order_service.infrastructure.client.InventoryServiceClient.ReservationItem;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient.ProductResponse;
import com.example.order_service.infrastructure.client.VoucherServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderSagaOrchestrator {

    private final OrderRepository orderRepository;
    private final InventoryServiceClient inventoryClient;
    private final CartGrpcClient cartClient;
    private final ProductServiceClient productClient;
    private final VoucherServiceClient voucherClient;

    @Transactional
    public Order executeCreateOrderSaga(Order order, String authToken) {
        try {
            log.info("Starting saga for order {}", order.getIdValue());

            verifyOrderItemPrices(order);

            List<ReservationItem> items = order.getItems().stream()
                    .map(item -> new ReservationItem(
                            item.getProductId().getValue(),
                            item.getQuantity().getValue()))
                    .toList();

            String reservationId = inventoryClient.reserveStock(order.getIdValue(), items);
            order.assignReservation(ReservationId.of(reservationId));
            order.markInventoryReserved();
            order = orderRepository.save(order);
            log.info("Inventory reserved for order {}: reservationId={}", order.getIdValue(), reservationId);

            order.markPaymentPending();
            order = orderRepository.save(order);

            simulatePaymentProcessing(order);

            order.markPaymentCompleted();
            order = orderRepository.save(order);
            log.info("Payment completed for order {}", order.getIdValue());

            inventoryClient.confirmReservation(reservationId);
            order.markConfirmed();
            order = orderRepository.save(order);
            log.info("Order {} confirmed", order.getIdValue());

            try {
                cartClient.clearCart(order.getUserIdValue());
            } catch (Exception e) {
                log.warn("Failed to clear cart for user {}: {}", order.getUserIdValue(), e.getMessage());
            }

            return order;

        } catch (Exception e) {
            log.error("Saga failed for order {}: {}", order.getIdValue(), e.getMessage());

            String reservationIdRaw = order.getReservationId() != null
                    ? order.getReservationId().getValue() : null;
            if (reservationIdRaw != null) {
                try {
                    inventoryClient.releaseReservation(reservationIdRaw);
                    log.info("Released reservation {} for failed order {}", reservationIdRaw, order.getIdValue());
                } catch (Exception ce) {
                    log.error("Failed to release reservation {}: {}", reservationIdRaw, ce.getMessage());
                }
            }

            order.markFailed(e.getMessage());
            orderRepository.save(order);

            throw e;
        }
    }

    @Transactional
    public void executeCancelOrderSaga(Order order) {
        log.info("Executing cancel saga for order {}", order.getIdValue());

        String reservationIdRaw = order.getReservationId() != null
                ? order.getReservationId().getValue() : null;
        if (reservationIdRaw != null) {
            try {
                inventoryClient.releaseReservation(reservationIdRaw);
                log.info("Released reservation {} for cancelled order {}", reservationIdRaw, order.getIdValue());
            } catch (Exception e) {
                log.warn("Failed to release inventory for cancelled order {}: {}",
                        order.getIdValue(), e.getMessage());
            }
        }

        String voucherCodeRaw = order.getVoucherCode() != null
                ? order.getVoucherCode().getValue() : null;
        if (voucherCodeRaw != null && !voucherCodeRaw.isBlank()) {
            voucherClient.releaseVoucher(voucherCodeRaw, order.getIdValue().toString());
        }

        order.markCancelled("Cancelled by user");
        orderRepository.save(order);
        log.info("Order {} cancelled", order.getIdValue());
    }

    private void verifyOrderItemPrices(Order order) {
        for (OrderItem item : order.getItems()) {
            ProductResponse current = productClient.getProduct(item.getProductId().getValue())
                    .orElseThrow(() -> new ServiceUnavailableException(
                            "Product " + item.getProductId().getValue() + " not found during price verification"));

            BigDecimal recordedPrice = item.getUnitPrice().getValue();
            BigDecimal currentPrice = current.price();

            if (recordedPrice.compareTo(currentPrice) != 0) {
                log.warn("Price mismatch for product {} on order {}: recorded={}, current={}",
                        item.getProductId().getValue(), order.getIdValue(), recordedPrice, currentPrice);
                throw new ServiceUnavailableException(
                        "Price for product '" + current.name() + "' has changed from "
                                + recordedPrice + " to " + currentPrice
                                + ". Please recreate your order with the updated price.");
            }
        }
        log.debug("Price verification passed for order {}", order.getIdValue());
    }

    private void simulatePaymentProcessing(Order order) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
