package com.example.order_service.domain.service;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.exception.ServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderDomainServiceTest {

    private OrderDomainService domainService;

    @BeforeEach
    void setUp() {
        domainService = new OrderDomainService();
    }

    // -----------------------------------------------------------------------
    // validateReturnWindow
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("validateReturnWindow: within window passes without exception")
    void validateReturnWindow_withinWindow_noException() {
        Order order = deliveredOrder(LocalDateTime.now().minusDays(10));
        assertThatNoException().isThrownBy(() -> domainService.validateReturnWindow(order));
    }

    @Test
    @DisplayName("validateReturnWindow: exactly on boundary (day 30) passes")
    void validateReturnWindow_onBoundary_noException() {
        Order order = deliveredOrder(LocalDateTime.now().minusDays(30).plusSeconds(10));
        assertThatNoException().isThrownBy(() -> domainService.validateReturnWindow(order));
    }

    @Test
    @DisplayName("validateReturnWindow: expired window (day 31) throws ServiceUnavailableException")
    void validateReturnWindow_expired_throwsException() {
        Order order = deliveredOrder(LocalDateTime.now().minusDays(31));
        assertThrows(ServiceUnavailableException.class,
                () -> domainService.validateReturnWindow(order));
    }

    @Test
    @DisplayName("validateReturnWindow: null deliveredAt throws ServiceUnavailableException")
    void validateReturnWindow_nullDeliveredAt_throwsException() {
        Order order = Order.reconstitute(
                OrderId.of(1L), UserId.of(1L), IdempotencyKey.of("k"),
                OrderStatus.DELIVERED, Money.of(BigDecimal.TEN),
                null, null, null, null, null,
                null, null,
                LocalDateTime.now(), LocalDateTime.now(),
                null, null, // deliveredAt = null
                null, null, null
        );
        assertThrows(ServiceUnavailableException.class,
                () -> domainService.validateReturnWindow(order));
    }

    // -----------------------------------------------------------------------
    // validateRefundAmount
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("validateRefundAmount: amount less than total passes")
    void validateRefundAmount_lessThanTotal_noException() {
        Order order = orderWithTotal(new BigDecimal("100.00"));
        assertThatNoException().isThrownBy(
                () -> domainService.validateRefundAmount(order, new BigDecimal("50.00")));
    }

    @Test
    @DisplayName("validateRefundAmount: amount equal to total passes")
    void validateRefundAmount_equalToTotal_noException() {
        Order order = orderWithTotal(new BigDecimal("100.00"));
        assertThatNoException().isThrownBy(
                () -> domainService.validateRefundAmount(order, new BigDecimal("100.00")));
    }

    @Test
    @DisplayName("validateRefundAmount: amount exceeds total throws ServiceUnavailableException")
    void validateRefundAmount_exceedsTotal_throwsException() {
        Order order = orderWithTotal(new BigDecimal("100.00"));
        assertThrows(ServiceUnavailableException.class,
                () -> domainService.validateRefundAmount(order, new BigDecimal("100.01")));
    }

    @Test
    @DisplayName("validateRefundAmount: null amount passes (optional field)")
    void validateRefundAmount_nullAmount_noException() {
        Order order = orderWithTotal(new BigDecimal("100.00"));
        assertThatNoException().isThrownBy(
                () -> domainService.validateRefundAmount(order, null));
    }

    // helpers
    private Order deliveredOrder(LocalDateTime deliveredAt) {
        return Order.reconstitute(
                OrderId.of(1L), UserId.of(1L), IdempotencyKey.of("k"),
                OrderStatus.DELIVERED, Money.of(new BigDecimal("99.99")),
                null, null, null, null, null,
                null, null,
                LocalDateTime.now(), LocalDateTime.now(),
                null, deliveredAt,
                null, null, null
        );
    }

    private Order orderWithTotal(BigDecimal total) {
        return Order.reconstitute(
                OrderId.of(1L), UserId.of(1L), IdempotencyKey.of("k"),
                OrderStatus.DELIVERED, Money.of(total),
                null, null, null, null, null,
                null, null,
                LocalDateTime.now(), LocalDateTime.now(),
                null, LocalDateTime.now().minusDays(1),
                null, null, null
        );
    }
}
