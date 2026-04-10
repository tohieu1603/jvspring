package com.example.order_service.application.service;

import com.example.order_service.application.dto.*;
import com.example.order_service.domain.*;
import com.example.order_service.exception.*;
import com.example.order_service.infrastructure.client.CartServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.event.*;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for OrderApplicationService.
 * All external dependencies are mocked with Mockito.
 */
@ExtendWith(MockitoExtension.class)
class OrderApplicationServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private OrderSagaOrchestrator sagaOrchestrator;

    @Mock
    private ProductServiceClient productClient;

    @Mock
    private CartServiceClient cartClient;

    @Mock
    private OrderEventPublisher eventPublisher;

    @InjectMocks
    private OrderApplicationService orderApplicationService;

    // --- Shared test fixtures ---

    private static final Long USER_ID = 1L;
    private static final Long ORDER_ID = 100L;
    private static final Long PRODUCT_ID = 42L;
    private static final String IDEMPOTENCY_KEY = "idem-key-abc123";
    private static final String AUTH_TOKEN = "Bearer test-token";
    private static final String SHIPPING_ADDRESS = "123 Main St, Springfield";

    private CreateOrderRequest createOrderRequest;
    private ProductServiceClient.ProductResponse activeProduct;

    @BeforeEach
    void setUp() {
        createOrderRequest = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder()
                        .productId(PRODUCT_ID)
                        .quantity(2)
                        .build()))
                .shippingAddress(SHIPPING_ADDRESS)
                .notes("Leave at door")
                .build();

        activeProduct = new ProductServiceClient.ProductResponse(
                PRODUCT_ID,
                "Widget Pro",
                new BigDecimal("49.99"),
                true
        );
    }

    // -------------------------------------------------------------------------
    // Helper: build a persisted Order with one item and status CONFIRMED
    // -------------------------------------------------------------------------
    private Order buildSavedOrder(Long id, Long userId, OrderStatus status) {
        OrderItem item = OrderItem.builder()
                .id(1L)
                .productId(PRODUCT_ID)
                .productName("Widget Pro")
                .unitPrice(new BigDecimal("49.99"))
                .quantity(2)
                .build();

        Order order = Order.builder()
                .id(id)
                .userId(userId)
                .idempotencyKey(IDEMPOTENCY_KEY)
                .status(status)
                .totalAmount(new BigDecimal("99.98"))
                .shippingAddress(SHIPPING_ADDRESS)
                .notes("Leave at door")
                .items(new java.util.ArrayList<>(List.of(item)))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        item.setOrder(order);
        return order;
    }

    // =========================================================================
    // testCreateOrderSuccess
    // =========================================================================

    @Test
    @DisplayName("createOrder: new idempotency key -> saves PENDING order -> runs saga -> publishes ORDER_PLACED")
    void testCreateOrderSuccess() {
        // Arrange
        when(idempotencyService.findByKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(Optional.of(activeProduct));

        // Simulate repository.save() returning an order with a generated ID
        Order pendingSavedOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.PENDING);
        when(orderRepository.save(any(Order.class))).thenReturn(pendingSavedOrder);

        // Simulate saga returning the order in CONFIRMED state
        Order confirmedOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.CONFIRMED);
        when(sagaOrchestrator.executeCreateOrderSaga(any(Order.class), eq(AUTH_TOKEN)))
                .thenReturn(confirmedOrder);

        // Act
        OrderDTO result = orderApplicationService.createOrder(USER_ID, IDEMPOTENCY_KEY, createOrderRequest, AUTH_TOKEN);

        // Assert: returned DTO matches confirmed order
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(ORDER_ID);
        assertThat(result.getUserId()).isEqualTo(USER_ID);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        // Verify idempotency record created with PROCESSING then updated to COMPLETED
        verify(idempotencyService).createRecord(eq(IDEMPOTENCY_KEY), isNull(), eq("PROCESSING"));
        verify(idempotencyService).updateRecord(eq(IDEMPOTENCY_KEY), eq(ORDER_ID), eq("COMPLETED"), isNull());

        // Verify ORDER_PLACED event published
        ArgumentCaptor<OrderPlacedEvent> eventCaptor = ArgumentCaptor.forClass(OrderPlacedEvent.class);
        verify(eventPublisher).publishOrderPlaced(eventCaptor.capture());
        OrderPlacedEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getOrderId()).isEqualTo(ORDER_ID);
        assertThat(publishedEvent.getUserId()).isEqualTo(USER_ID);
        assertThat(publishedEvent.getEventType()).isEqualTo("ORDER_PLACED");
    }

    // =========================================================================
    // testCreateOrderIdempotency
    // =========================================================================

    @Test
    @DisplayName("createOrder: duplicate idempotency key with existing orderId -> returns existing order without re-processing")
    void testCreateOrderIdempotency() {
        // Arrange: idempotency record already COMPLETED with the original order ID
        IdempotencyRecord existingRecord = IdempotencyRecord.builder()
                .idempotencyKey(IDEMPOTENCY_KEY)
                .orderId(ORDER_ID)
                .status("COMPLETED")
                .expiresAt(LocalDateTime.now().plusMinutes(20))
                .build();

        when(idempotencyService.findByKey(IDEMPOTENCY_KEY)).thenReturn(Optional.of(existingRecord));

        Order existingOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.CONFIRMED);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(existingOrder));

        // Act
        OrderDTO result = orderApplicationService.createOrder(USER_ID, IDEMPOTENCY_KEY, createOrderRequest, AUTH_TOKEN);

        // Assert: returns the existing order
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(ORDER_ID);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        // Verify no saga execution or new event publishing
        verify(sagaOrchestrator, never()).executeCreateOrderSaga(any(), any());
        verify(eventPublisher, never()).publishOrderPlaced(any());
        verify(productClient, never()).getProduct(any());
    }

    // =========================================================================
    // testCreateOrderInsufficientStock
    // =========================================================================

    @Test
    @DisplayName("createOrder: saga throws InsufficientStockException -> idempotency marked FAILED -> exception rethrown")
    void testCreateOrderInsufficientStock() {
        // Arrange
        when(idempotencyService.findByKey(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(Optional.of(activeProduct));

        Order pendingOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.PENDING);
        when(orderRepository.save(any(Order.class))).thenReturn(pendingOrder);

        when(sagaOrchestrator.executeCreateOrderSaga(any(Order.class), eq(AUTH_TOKEN)))
                .thenThrow(new InsufficientStockException(PRODUCT_ID));

        // Act + Assert
        assertThrows(InsufficientStockException.class, () ->
                orderApplicationService.createOrder(USER_ID, IDEMPOTENCY_KEY, createOrderRequest, AUTH_TOKEN));

        // Verify no order event published
        verify(eventPublisher, never()).publishOrderPlaced(any());

        // Verify idempotency record marked FAILED
        verify(idempotencyService).updateRecord(
                eq(IDEMPOTENCY_KEY),
                isNull(),
                eq("FAILED"),
                anyString()
        );
    }

    // =========================================================================
    // testCancelOrderSuccess
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: PENDING order owned by user -> saga executes -> status CANCELLED -> ORDER_CANCELLED published")
    void testCancelOrderSuccess() {
        // Arrange: order in PENDING state (cancellable)
        Order pendingOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.PENDING);
        when(orderRepository.findByIdWithLock(ORDER_ID)).thenReturn(Optional.of(pendingOrder));

        // saga modifies in place; stub does nothing (void method)
        doAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.markCancelled("Cancelled by user");
            return null;
        }).when(sagaOrchestrator).executeCancelOrderSaga(any(Order.class));

        // Act
        OrderDTO result = orderApplicationService.cancelOrder(USER_ID, ORDER_ID);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        // Verify saga was invoked
        verify(sagaOrchestrator).executeCancelOrderSaga(pendingOrder);

        // Verify ORDER_CANCELLED event published
        ArgumentCaptor<OrderCancelledEvent> eventCaptor = ArgumentCaptor.forClass(OrderCancelledEvent.class);
        verify(eventPublisher).publishOrderCancelled(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getOrderId()).isEqualTo(ORDER_ID);
        assertThat(eventCaptor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("ORDER_CANCELLED");
    }

    // =========================================================================
    // testCancelOrderAlreadyDelivered
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: DELIVERED order -> throws OrderNotCancellableException")
    void testCancelOrderAlreadyDelivered() {
        // Arrange: order already DELIVERED (cannot be cancelled)
        Order deliveredOrder = buildSavedOrder(ORDER_ID, USER_ID, OrderStatus.DELIVERED);
        when(orderRepository.findByIdWithLock(ORDER_ID)).thenReturn(Optional.of(deliveredOrder));

        // Act + Assert
        OrderNotCancellableException ex = assertThrows(
                OrderNotCancellableException.class,
                () -> orderApplicationService.cancelOrder(USER_ID, ORDER_ID)
        );

        assertThat(ex.getMessage()).contains(ORDER_ID.toString());

        // Verify no saga execution and no event published
        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
        verify(eventPublisher, never()).publishOrderCancelled(any());
    }

    // =========================================================================
    // testCancelOrderWrongUser
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: order belongs to different user -> throws OrderNotFoundException (403 semantics)")
    void testCancelOrderWrongUser() {
        // Arrange: order owned by a different user
        Long differentUserId = 999L;
        Order orderOwnedByOther = buildSavedOrder(ORDER_ID, differentUserId, OrderStatus.PENDING);
        when(orderRepository.findByIdWithLock(ORDER_ID)).thenReturn(Optional.of(orderOwnedByOther));

        // Act + Assert: service returns OrderNotFoundException to avoid leaking resource existence
        assertThrows(
                OrderNotFoundException.class,
                () -> orderApplicationService.cancelOrder(USER_ID, ORDER_ID)
        );

        // Verify no saga or event triggered
        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
        verify(eventPublisher, never()).publishOrderCancelled(any());
    }

    // =========================================================================
    // testCreateOrderFromCart_EmptyCart
    // =========================================================================

    @Test
    @DisplayName("createOrderFromCart: empty cart -> throws EmptyCartException")
    void testCreateOrderFromCartEmptyCart() {
        // Arrange
        when(cartClient.getCart(USER_ID, AUTH_TOKEN)).thenReturn(List.of());

        CreateOrderFromCartRequest cartRequest = CreateOrderFromCartRequest.builder()
                .shippingAddress(SHIPPING_ADDRESS)
                .build();

        // Act + Assert
        assertThrows(
                EmptyCartException.class,
                () -> orderApplicationService.createOrderFromCart(USER_ID, IDEMPOTENCY_KEY, cartRequest, AUTH_TOKEN)
        );
    }
}
