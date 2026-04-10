package com.example.order_service.integration;

import com.example.order_service.application.dto.*;
import com.example.order_service.application.service.OrderApplicationService;
import com.example.order_service.domain.*;
import com.example.order_service.exception.*;
import com.example.order_service.infrastructure.client.CartServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.event.*;
import com.example.order_service.infrastructure.persistence.IdempotencyRepository;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration test for the full Order flow.
 *
 * Uses:
 *  - @SpringBootTest to load the real application context
 *  - H2 in-memory database (configured via application-test.yml)
 *  - @MockBean to replace all outbound network calls (gRPC, REST, Kafka)
 *    so the test is self-contained and deterministic
 *
 * What is real:
 *  - OrderApplicationService, IdempotencyService, OrderSagaOrchestrator
 *  - JPA / H2 persistence (OrderRepository, IdempotencyRepository)
 *  - Full Spring transaction management
 *
 * What is mocked:
 *  - ProductServiceClient (REST to catalog-service)
 *  - CartServiceClient    (REST to cart-service)
 *  - InventoryServiceClient (gRPC/REST to inventory-service, lives inside saga)
 *  - OrderEventPublisher  (Kafka)
 *
 * The saga uses InventoryServiceClient; we inject a mock of that via
 * OrderSagaOrchestrator's collaborator.  Because OrderSagaOrchestrator itself
 * is a real Spring bean that is autowired by the context, we mock its
 * InventoryServiceClient collaborator — but it is simpler and more reliable
 * to @MockBean the orchestrator directly and have it perform only the
 * state-transition side-effects we care about (reserveStock / markCancelled).
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderFlowIntegrationTest {

    // -----------------------------------------------------------------------
    // Real beans (wired from Spring context / H2)
    // -----------------------------------------------------------------------

    @Autowired
    private OrderApplicationService orderApplicationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private IdempotencyRepository idempotencyRepository;

    // -----------------------------------------------------------------------
    // Mocked outbound collaborators  (@MockitoBean replaces deprecated @MockBean)
    // -----------------------------------------------------------------------

    @MockitoBean
    private ProductServiceClient productClient;

    @MockitoBean
    private CartServiceClient cartClient;

    /**
     * OrderSagaOrchestrator makes real calls to InventoryServiceClient and
     * CartServiceClient. We mock the entire orchestrator here so those
     * network calls never happen during integration tests. Each test
     * configures the behaviour it needs (e.g. reserving stock, releasing it).
     */
    @MockitoBean
    private OrderSagaOrchestrator sagaOrchestrator;

    @MockitoBean
    private OrderEventPublisher eventPublisher;

    // -----------------------------------------------------------------------
    // Constants
    // -----------------------------------------------------------------------

    private static final Long USER_ID = 1L;
    private static final Long PRODUCT_ID = 42L;
    private static final String SHIPPING_ADDRESS = "456 Oak Ave, Shelbyville";
    private static final String AUTH_TOKEN = "test-token";

    private ProductServiceClient.ProductResponse activeProduct;

    // -----------------------------------------------------------------------
    // Setup – wipe DB between tests (each test gets its own idempotency key)
    // -----------------------------------------------------------------------

    @BeforeEach
    void setUp() {
        // H2 create-drop re-creates schema per context; manual cleanup keeps
        // tests independent when context is shared across the test class.
        orderRepository.deleteAll();
        idempotencyRepository.deleteAll();

        activeProduct = new ProductServiceClient.ProductResponse(
                PRODUCT_ID, "Gadget X", new BigDecimal("29.99"), true);

        // Default: product lookup succeeds
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(Optional.of(activeProduct));
    }

    // =========================================================================
    // 1. Full create-order flow: DB state + event verified
    // =========================================================================

    @Test
    @DisplayName("createOrder: persists order, runs saga, publishes ORDER_PLACED event")
    void testCreateOrderFullFlow() {
        // Arrange
        String idempotencyKey = "it-key-create-001";
        CreateOrderRequest request = buildCreateOrderRequest();

        // Saga: mark order CONFIRMED (simulates successful saga execution)
        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.markInventoryReserved();
            order.markPaymentPending();
            order.markPaymentCompleted();
            order.markConfirmed();
            orderRepository.save(order);
            return order;
        }).when(sagaOrchestrator).executeCreateOrderSaga(any(Order.class), anyString());

        // Act
        OrderDTO dto = orderApplicationService.createOrder(USER_ID, idempotencyKey, request, AUTH_TOKEN);

        // Assert: returned DTO
        assertThat(dto).isNotNull();
        assertThat(dto.getUserId()).isEqualTo(USER_ID);
        assertThat(dto.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(dto.getShippingAddress()).isEqualTo(SHIPPING_ADDRESS);
        assertThat(dto.getItems()).hasSize(1);
        assertThat(dto.getTotalAmount()).isEqualByComparingTo(new BigDecimal("59.98")); // 29.99 * 2

        // Assert: DB state
        Optional<Order> dbOrder = orderRepository.findById(dto.getId());
        assertThat(dbOrder).isPresent();
        assertThat(dbOrder.get().getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(dbOrder.get().getItems()).hasSize(1);

        // Assert: idempotency record updated to COMPLETED
        Optional<IdempotencyRecord> record = idempotencyRepository.findById(idempotencyKey);
        assertThat(record).isPresent();
        assertThat(record.get().getStatus()).isEqualTo("COMPLETED");
        assertThat(record.get().getOrderId()).isEqualTo(dto.getId());

        // Assert: ORDER_PLACED event published exactly once
        ArgumentCaptor<OrderPlacedEvent> eventCaptor = ArgumentCaptor.forClass(OrderPlacedEvent.class);
        verify(eventPublisher, times(1)).publishOrderPlaced(eventCaptor.capture());
        OrderPlacedEvent event = eventCaptor.getValue();
        assertThat(event.getOrderId()).isEqualTo(dto.getId());
        assertThat(event.getUserId()).isEqualTo(USER_ID);
        assertThat(event.getEventType()).isEqualTo("ORDER_PLACED");
        assertThat(event.getItems()).hasSize(1);
    }

    // =========================================================================
    // 2. Cancel order: DB state + event + inventory release verified
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: PENDING order -> DB updated to CANCELLED -> ORDER_CANCELLED published")
    void testCancelOrderFullFlow() {
        // Arrange: create a PENDING order directly in DB (skip the saga)
        Order pendingOrder = persistPendingOrder("it-key-cancel-001");

        // Saga cancel: sets status to CANCELLED (mirrors real saga behaviour)
        doAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            o.markCancelled("Cancelled by user");
            orderRepository.save(o);
            return null;
        }).when(sagaOrchestrator).executeCancelOrderSaga(any(Order.class));

        // Act
        OrderDTO dto = orderApplicationService.cancelOrder(USER_ID, pendingOrder.getId());

        // Assert: DTO
        assertThat(dto.getStatus()).isEqualTo(OrderStatus.CANCELLED);

        // Assert: DB
        Order dbOrder = orderRepository.findById(pendingOrder.getId()).orElseThrow();
        assertThat(dbOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(dbOrder.getFailureReason()).isEqualTo("Cancelled by user");

        // Assert: cancel saga executed once
        verify(sagaOrchestrator, times(1)).executeCancelOrderSaga(any(Order.class));

        // Assert: ORDER_CANCELLED event published
        ArgumentCaptor<OrderCancelledEvent> eventCaptor = ArgumentCaptor.forClass(OrderCancelledEvent.class);
        verify(eventPublisher, times(1)).publishOrderCancelled(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getOrderId()).isEqualTo(pendingOrder.getId());
        assertThat(eventCaptor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(eventCaptor.getValue().getEventType()).isEqualTo("ORDER_CANCELLED");
    }

    // =========================================================================
    // 3. Idempotency: same key returns the same order, no second saga run
    // =========================================================================

    @Test
    @DisplayName("createOrder: duplicate idempotency key returns existing order without re-running saga")
    void testCreateOrderIdempotency() {
        // Arrange: first call succeeds
        String idempotencyKey = "it-key-idem-001";
        CreateOrderRequest request = buildCreateOrderRequest();

        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.markConfirmed();
            orderRepository.save(order);
            return order;
        }).when(sagaOrchestrator).executeCreateOrderSaga(any(Order.class), anyString());

        OrderDTO first = orderApplicationService.createOrder(USER_ID, idempotencyKey, request, AUTH_TOKEN);

        // Reset mocks call counts so we can verify second call separately
        clearInvocations(sagaOrchestrator, eventPublisher, productClient);

        // Act: second call with the exact same idempotency key
        OrderDTO second = orderApplicationService.createOrder(USER_ID, idempotencyKey, request, AUTH_TOKEN);

        // Assert: same order returned
        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(second.getStatus()).isEqualTo(first.getStatus());

        // Assert: no second saga execution, no second event
        verify(sagaOrchestrator, never()).executeCreateOrderSaga(any(), any());
        verify(eventPublisher, never()).publishOrderPlaced(any());
        verify(productClient, never()).getProduct(any());
    }

    // =========================================================================
    // 4. Saga failure: order NOT persisted in CONFIRMED state, marked FAILED
    // =========================================================================

    @Test
    @DisplayName("createOrder: saga throws InsufficientStockException -> order marked FAILED, no event published")
    void testCreateOrderSagaFailure() {
        // Arrange
        String idempotencyKey = "it-key-fail-001";
        CreateOrderRequest request = buildCreateOrderRequest();

        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.markFailed("Insufficient stock for product: " + PRODUCT_ID);
            orderRepository.save(order);
            throw new InsufficientStockException(PRODUCT_ID);
        }).when(sagaOrchestrator).executeCreateOrderSaga(any(Order.class), anyString());

        // Act + Assert
        assertThrows(InsufficientStockException.class,
                () -> orderApplicationService.createOrder(USER_ID, idempotencyKey, request, AUTH_TOKEN));

        // Assert: DB has the order in FAILED state (saga saved it before throwing)
        List<Order> orders = orderRepository.findAll();
        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getStatus()).isEqualTo(OrderStatus.FAILED);

        // Assert: idempotency record marked FAILED
        Optional<IdempotencyRecord> record = idempotencyRepository.findById(idempotencyKey);
        assertThat(record).isPresent();
        assertThat(record.get().getStatus()).isEqualTo("FAILED");

        // Assert: no ORDER_PLACED event
        verify(eventPublisher, never()).publishOrderPlaced(any());
    }

    // =========================================================================
    // 5. Cancel non-cancellable order (DELIVERED) -> exception
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: DELIVERED order -> throws OrderNotCancellableException, no saga, no event")
    void testCancelDeliveredOrder() {
        // Arrange: persist a DELIVERED order directly in DB
        Order deliveredOrder = persistOrderWithStatus("it-key-delivered-001", OrderStatus.DELIVERED);

        // Act + Assert
        assertThrows(OrderNotCancellableException.class,
                () -> orderApplicationService.cancelOrder(USER_ID, deliveredOrder.getId()));

        // Verify DB unchanged
        assertThat(orderRepository.findById(deliveredOrder.getId()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.DELIVERED);

        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
        verify(eventPublisher, never()).publishOrderCancelled(any());
    }

    // =========================================================================
    // 6. Cancel order belonging to a different user -> 404 (not exposed)
    // =========================================================================

    @Test
    @DisplayName("cancelOrder: order owned by another user -> throws OrderNotFoundException")
    void testCancelOrderWrongUser() {
        // Arrange: order belongs to USER_ID=1, requester is USER_ID=99
        Order order = persistPendingOrder("it-key-wronguser-001");

        assertThrows(OrderNotFoundException.class,
                () -> orderApplicationService.cancelOrder(99L, order.getId()));

        // DB unchanged
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING);

        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
        verify(eventPublisher, never()).publishOrderCancelled(any());
    }

    // =========================================================================
    // 7. createOrderFromCart: empty cart -> throws EmptyCartException
    // =========================================================================

    @Test
    @DisplayName("createOrderFromCart: empty cart -> throws EmptyCartException")
    void testCreateOrderFromCartEmptyCart() {
        when(cartClient.getCart(USER_ID, AUTH_TOKEN)).thenReturn(List.of());

        CreateOrderFromCartRequest cartRequest = CreateOrderFromCartRequest.builder()
                .shippingAddress(SHIPPING_ADDRESS)
                .build();

        assertThrows(EmptyCartException.class,
                () -> orderApplicationService.createOrderFromCart(
                        USER_ID, "it-key-emptycart-001", cartRequest, AUTH_TOKEN));
    }

    // =========================================================================
    // 8. createOrderFromCart: cart with items -> full order flow
    // =========================================================================

    @Test
    @DisplayName("createOrderFromCart: cart has items -> creates order and publishes ORDER_PLACED")
    void testCreateOrderFromCartSuccess() {
        // Arrange: cart has one item
        CartServiceClient.CartItemResponse cartItem =
                new CartServiceClient.CartItemResponse(PRODUCT_ID, "Gadget X", new BigDecimal("29.99"), 3);
        when(cartClient.getCart(USER_ID, AUTH_TOKEN)).thenReturn(List.of(cartItem));

        doAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.markConfirmed();
            orderRepository.save(order);
            return order;
        }).when(sagaOrchestrator).executeCreateOrderSaga(any(Order.class), anyString());

        CreateOrderFromCartRequest cartRequest = CreateOrderFromCartRequest.builder()
                .shippingAddress(SHIPPING_ADDRESS)
                .notes("Ring bell")
                .build();

        // Act
        OrderDTO dto = orderApplicationService.createOrderFromCart(
                USER_ID, "it-key-cartflow-001", cartRequest, AUTH_TOKEN);

        // Assert
        assertThat(dto).isNotNull();
        assertThat(dto.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(dto.getTotalAmount()).isEqualByComparingTo(new BigDecimal("89.97")); // 29.99 * 3

        verify(eventPublisher, times(1)).publishOrderPlaced(any(OrderPlacedEvent.class));

        // DB state
        assertThat(orderRepository.findAll()).hasSize(1);
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private CreateOrderRequest buildCreateOrderRequest() {
        return CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder()
                        .productId(PRODUCT_ID)
                        .quantity(2)
                        .build()))
                .shippingAddress(SHIPPING_ADDRESS)
                .notes("Integration test order")
                .build();
    }

    /**
     * Directly persists a PENDING order (with one item) to H2 — skips the
     * service layer so tests that focus on cancel/read behaviour don't also
     * exercise the create path.
     */
    private Order persistPendingOrder(String idempotencyKey) {
        return persistOrderWithStatus(idempotencyKey, OrderStatus.PENDING);
    }

    private Order persistOrderWithStatus(String idempotencyKey, OrderStatus status) {
        Order order = Order.builder()
                .userId(USER_ID)
                .idempotencyKey(idempotencyKey)
                .status(status)
                .totalAmount(new BigDecimal("59.98"))
                .shippingAddress(SHIPPING_ADDRESS)
                .notes("Direct DB insert for test")
                .items(new java.util.ArrayList<>())
                .build();

        OrderItem item = OrderItem.builder()
                .productId(PRODUCT_ID)
                .productName("Gadget X")
                .unitPrice(new BigDecimal("29.99"))
                .quantity(2)
                .build();

        order.addItem(item);
        return orderRepository.save(order);
    }
}
