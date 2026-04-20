package com.example.order_service.integration;

import com.example.order_service.application.command.CancelOrderCommand;
import com.example.order_service.application.command.CancelOrderCommandHandler;
import com.example.order_service.application.command.CreateOrderCommand;
import com.example.order_service.application.command.CreateOrderCommandHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.IdempotencyService;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.OrderNotFoundException;
import com.example.order_service.exception.OrderNotCancellableException;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.UserProfileServiceClient;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import com.example.order_service.interfaces.rest.dto.CreateOrderRequest;
import com.example.order_service.interfaces.rest.dto.OrderItemRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
 * Unit tests for order flow (create + cancel), replacing old SpringBootTest integration tests.
 */
@ExtendWith(MockitoExtension.class)
class OrderFlowIntegrationTest {

    @Mock OrderRepository orderRepository;
    @Mock IdempotencyService idempotencyService;
    @Mock OrderSagaOrchestrator sagaOrchestrator;
    @Mock ProductServiceClient productClient;
    @Mock UserProfileServiceClient userProfileClient;
    @Mock OrderDtoMapper dtoMapper;

    @InjectMocks
    CreateOrderCommandHandler createHandler;

    private static final Long USER_ID = 1L;
    private static final Long PRODUCT_ID = 42L;
    private static final String SHIPPING_ADDRESS = "456 Oak Ave, Shelbyville";
    private static final String AUTH_TOKEN = "test-token";
    private static final String IDEM_KEY = "it-key-001";

    @Test
    @DisplayName("createOrder: new order created and saga executed")
    void testCreateOrderFullFlow() {
        when(idempotencyService.findByKey(IDEM_KEY)).thenReturn(Optional.empty());
        when(idempotencyService.createRecord(eq(IDEM_KEY), isNull(), eq("PROCESSING")))
                .thenReturn(idemRecord(IDEM_KEY, null, "PROCESSING"));

        ProductServiceClient.ProductResponse product =
                new ProductServiceClient.ProductResponse(PRODUCT_ID, "Gadget X", new BigDecimal("29.99"), true);
        when(productClient.getProduct(PRODUCT_ID)).thenReturn(Optional.of(product));

        Order saved = order(1L, OrderStatus.PENDING);
        Order confirmed = order(1L, OrderStatus.CONFIRMED);
        when(orderRepository.save(any())).thenReturn(saved);
        when(sagaOrchestrator.executeCreateOrderSaga(any(), eq(AUTH_TOKEN))).thenReturn(confirmed);

        OrderDTO dto = OrderDTO.builder().id(1L).status(OrderStatus.CONFIRMED).build();
        when(dtoMapper.toDTO(confirmed)).thenReturn(dto);

        CreateOrderRequest request = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder().productId(PRODUCT_ID).quantity(2).build()))
                .shippingAddress(SHIPPING_ADDRESS)
                .build();

        OrderDTO result = createHandler.handle(new CreateOrderCommand(USER_ID, IDEM_KEY, request, AUTH_TOKEN));

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(sagaOrchestrator).executeCreateOrderSaga(any(), eq(AUTH_TOKEN));
        verify(idempotencyService).updateRecord(eq(IDEM_KEY), eq(1L), eq("COMPLETED"), isNull());
    }

    @Test
    @DisplayName("cancelOrder: PENDING order cancelled successfully")
    void testCancelOrderSuccess() {
        Order pendingOrder = order(1L, OrderStatus.PENDING);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(pendingOrder));

        OrderDtoMapper mapper = mock(OrderDtoMapper.class);
        CancelOrderCommandHandler cancelHandler = new CancelOrderCommandHandler(orderRepository, sagaOrchestrator, mapper);

        OrderDTO dto = OrderDTO.builder().id(1L).status(OrderStatus.CANCELLED).build();
        when(mapper.toDTO(pendingOrder)).thenReturn(dto);

        OrderDTO result = cancelHandler.handle(new CancelOrderCommand(USER_ID, 1L));
        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(sagaOrchestrator).executeCancelOrderSaga(pendingOrder);
    }

    @Test
    @DisplayName("cancelOrder: DELIVERED order throws OrderNotCancellableException")
    void testCancelDeliveredOrder() {
        Order deliveredOrder = order(1L, OrderStatus.DELIVERED);
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(deliveredOrder));

        OrderDtoMapper mapper = mock(OrderDtoMapper.class);
        CancelOrderCommandHandler cancelHandler = new CancelOrderCommandHandler(orderRepository, sagaOrchestrator, mapper);

        assertThrows(OrderNotCancellableException.class,
                () -> cancelHandler.handle(new CancelOrderCommand(USER_ID, 1L)));
        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
    }

    @Test
    @DisplayName("cancelOrder: order owned by another user throws OrderNotFoundException")
    void testCancelOrderWrongUser() {
        Order pendingOrder = order(1L, OrderStatus.PENDING); // userId = USER_ID = 1
        when(orderRepository.findByIdWithLock(1L)).thenReturn(Optional.of(pendingOrder));

        OrderDtoMapper mapper = mock(OrderDtoMapper.class);
        CancelOrderCommandHandler cancelHandler = new CancelOrderCommandHandler(orderRepository, sagaOrchestrator, mapper);

        assertThrows(OrderNotFoundException.class,
                () -> cancelHandler.handle(new CancelOrderCommand(99L, 1L)));
        verify(sagaOrchestrator, never()).executeCancelOrderSaga(any());
    }

    // helpers
    private Order order(Long id, OrderStatus status) {
        ShippingAddress shippingAddress = ShippingAddress.of("456 Oak Ave", null, null, "Shelbyville", null, null);
        return Order.reconstitute(
                OrderId.of(id), UserId.of(USER_ID), IdempotencyKey.of(IDEM_KEY),
                status, Money.of(new BigDecimal("59.98")),
                shippingAddress,
                null, null, null, null,
                null, null,
                LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, null, null
        );
    }

    private IdempotencyRecord idemRecord(String key, Long orderId, String status) {
        IdempotencyKey iKey = IdempotencyKey.of(key);
        OrderId oId = orderId != null ? OrderId.of(orderId) : null;
        return IdempotencyRecord.reconstitute(
                iKey, oId, status, null,
                LocalDateTime.now(),
                LocalDateTime.now().plusMinutes(30),
                null
        );
    }
}
