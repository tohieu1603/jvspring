package com.example.order_service.application.command;

import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.IdempotencyService;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.DuplicateOrderException;
import com.example.order_service.exception.ServiceUnavailableException;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient.ProductResponse;
import com.example.order_service.infrastructure.client.UserProfileServiceClient;
import com.example.order_service.infrastructure.client.UserProfileServiceClient.AddressSnapshot;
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

@ExtendWith(MockitoExtension.class)
class CreateOrderCommandHandlerTest {

    @Mock OrderRepository orderRepository;
    @Mock IdempotencyService idempotencyService;
    @Mock OrderSagaOrchestrator sagaOrchestrator;
    @Mock ProductServiceClient productClient;
    @Mock UserProfileServiceClient userProfileClient;
    @Mock OrderDtoMapper dtoMapper;

    @InjectMocks
    CreateOrderCommandHandler handler;

    private static final Long USER_ID = 1L;
    private static final String IDEM_KEY = "test-key-123";
    private static final String AUTH_TOKEN = "Bearer test-token";

    @Test
    @DisplayName("idempotency: existing COMPLETED key returns cached order without re-running saga")
    void createOrder_idempotency_returnsExistingOrder() {
        IdempotencyRecord existing = idemRecord(IDEM_KEY, 42L, "COMPLETED");
        when(idempotencyService.findByKey(IDEM_KEY)).thenReturn(Optional.of(existing));

        Order savedOrder = order(42L, OrderStatus.CONFIRMED);
        when(orderRepository.findById(42L)).thenReturn(Optional.of(savedOrder));

        OrderDTO expectedDto = OrderDTO.builder().id(42L).userId(USER_ID).build();
        when(dtoMapper.toDTO(savedOrder)).thenReturn(expectedDto);

        CreateOrderRequest request = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder().productId(1L).quantity(1).build()))
                .shippingAddress("Some address")
                .build();

        OrderDTO result = handler.handle(new CreateOrderCommand(USER_ID, IDEM_KEY, request, AUTH_TOKEN));

        assertThat(result.getId()).isEqualTo(42L);
        verify(sagaOrchestrator, never()).executeCreateOrderSaga(any(), any());
    }

    @Test
    @DisplayName("idempotency: PROCESSING key with no orderId throws DuplicateOrderException")
    void createOrder_duplicateInFlight_throwsDuplicateOrderException() {
        IdempotencyRecord inFlight = idemRecord(IDEM_KEY, null, "PROCESSING");
        when(idempotencyService.findByKey(IDEM_KEY)).thenReturn(Optional.of(inFlight));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder().productId(1L).quantity(1).build()))
                .shippingAddress("Some address")
                .build();

        assertThrows(DuplicateOrderException.class,
                () -> handler.handle(new CreateOrderCommand(USER_ID, IDEM_KEY, request, AUTH_TOKEN)));
    }

    @Test
    @DisplayName("address snapshot resolved from addressId and stored on order")
    void createOrder_addressSnapshot_resolvedFromAddressId() {
        when(idempotencyService.findByKey(IDEM_KEY)).thenReturn(Optional.empty());
        when(idempotencyService.createRecord(eq(IDEM_KEY), isNull(), eq("PROCESSING")))
                .thenReturn(idemRecord(IDEM_KEY, null, "PROCESSING"));
        doNothing().when(idempotencyService).updateRecord(anyString(), anyLong(), anyString(), any());

        AddressSnapshot snap = new AddressSnapshot(10L, "Nguyen Van A", "0901234567",
                "123 Main St", "Phuong 1", "Q1", "HCM", "Vietnam", "700000");
        when(userProfileClient.getAddress(USER_ID, 10L)).thenReturn(Optional.of(snap));

        ProductResponse product = new ProductResponse(1L, "Test Product", new BigDecimal("100000"), true);
        when(productClient.getProduct(1L)).thenReturn(Optional.of(product));

        Order saved = order(1L, OrderStatus.PENDING);
        Order confirmed = order(1L, OrderStatus.CONFIRMED);
        when(orderRepository.save(any())).thenReturn(saved);
        when(sagaOrchestrator.executeCreateOrderSaga(any(), anyString())).thenReturn(confirmed);

        OrderDTO expectedDto = OrderDTO.builder().id(1L).addressId(10L).build();
        when(dtoMapper.toDTO(confirmed)).thenReturn(expectedDto);

        CreateOrderRequest request = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder().productId(1L).quantity(1).build()))
                .addressId(10L)
                .build();

        OrderDTO result = handler.handle(new CreateOrderCommand(USER_ID, IDEM_KEY, request, AUTH_TOKEN));

        assertThat(result.getAddressId()).isEqualTo(10L);
        verify(userProfileClient).getAddress(USER_ID, 10L);
    }

    @Test
    @DisplayName("no address provided throws ServiceUnavailableException")
    void createOrder_noAddress_throwsException() {
        when(idempotencyService.findByKey(IDEM_KEY)).thenReturn(Optional.empty());
        when(idempotencyService.createRecord(anyString(), any(), anyString()))
                .thenReturn(idemRecord(IDEM_KEY, null, "PROCESSING"));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .items(List.of(OrderItemRequest.builder().productId(1L).quantity(1).build()))
                .build();

        assertThrows(ServiceUnavailableException.class,
                () -> handler.handle(new CreateOrderCommand(USER_ID, IDEM_KEY, request, AUTH_TOKEN)));
    }

    // helpers
    private Order order(Long id, OrderStatus status) {
        return Order.reconstitute(
                OrderId.of(id), UserId.of(USER_ID), IdempotencyKey.of("key"),
                status, Money.of(BigDecimal.TEN),
                null, null, null, null, null,
                null, null,
                LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, null, null
        );
    }

    private IdempotencyRecord idemRecord(String key, Long orderId, String status) {
        IdempotencyKey iKey = IdempotencyKey.of(key);
        com.example.order_service.domain.model.order.valueobject.OrderId oId =
                orderId != null ? com.example.order_service.domain.model.order.valueobject.OrderId.of(orderId) : null;
        return IdempotencyRecord.reconstitute(
                iKey, oId, status, null,
                LocalDateTime.now(),
                LocalDateTime.now().plusMinutes(30),
                null
        );
    }
}
