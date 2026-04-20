package com.example.order_service.domain.service;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.exception.ServiceUnavailableException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class OrderDomainService {

    public static final int RETURN_WINDOW_DAYS = 30;
    public static final int MAX_ITEM_QUANTITY = 999;

    /**
     * Validates that the return window has not expired.
     */
    public void validateReturnWindow(Order order) {
        LocalDateTime deliveredAt = order.getDeliveredAt();
        if (deliveredAt == null) {
            throw new ServiceUnavailableException(
                    "Order " + order.getIdValue() + " delivery timestamp is missing; cannot process return");
        }
        if (deliveredAt.plusDays(RETURN_WINDOW_DAYS).isBefore(LocalDateTime.now())) {
            throw new ServiceUnavailableException(
                    "Return window of " + RETURN_WINDOW_DAYS + " days has expired for order " + order.getIdValue());
        }
    }

    /**
     * Validates that the requested refund amount does not exceed the order total.
     */
    public void validateRefundAmount(Order order, BigDecimal refundAmount) {
        if (refundAmount != null && refundAmount.compareTo(order.getTotalAmount().getValue()) > 0) {
            throw new ServiceUnavailableException("Refund amount exceeds order total");
        }
    }
}
