package com.example.order_service.application.service;

import com.example.order_service.application.dto.*;
import com.example.order_service.domain.*;
import com.example.order_service.exception.*;
import com.example.order_service.infrastructure.client.CartServiceClient;
import com.example.order_service.infrastructure.client.CartServiceClient.CartItemResponse;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient.ProductResponse;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderApplicationService {

    private final OrderRepository orderRepository;
    private final IdempotencyService idempotencyService;
    private final OrderSagaOrchestrator sagaOrchestrator;
    private final ProductServiceClient productClient;
    private final CartServiceClient cartClient;

    /**
     * Create order with idempotency key to prevent duplicate orders.
     */
    @Transactional
    public OrderDTO createOrder(Long userId, String idempotencyKey,
                                CreateOrderRequest request, String authToken) {
        log.info("Creating order for user {} with idempotency key {}", userId, idempotencyKey);

        // Check idempotency - prevent duplicate orders
        var existingRecord = idempotencyService.findByKey(idempotencyKey);
        if (existingRecord.isPresent()) {
            Long existingOrderId = existingRecord.get().getOrderId();
            if (existingOrderId != null) {
                log.info("Found existing order {} for idempotency key {}", existingOrderId, idempotencyKey);
                return getOrderById(userId, existingOrderId);
            }
            throw new DuplicateOrderException(idempotencyKey, null);
        }

        // Create idempotency record first (processing state)
        idempotencyService.createRecord(idempotencyKey, null, "PROCESSING");

        try {
            // Create order entity
            Order order = Order.builder()
                    .userId(userId)
                    .idempotencyKey(idempotencyKey)
                    .status(OrderStatus.PENDING)
                    .totalAmount(BigDecimal.ZERO)
                    .shippingAddress(request.getShippingAddress())
                    .notes(request.getNotes())
                    .build();

            // Add items with validation
            for (OrderItemRequest itemReq : request.getItems()) {
                ProductResponse product = productClient.getProduct(itemReq.getProductId())
                        .orElseThrow(() -> new ServiceUnavailableException(
                                "Product " + itemReq.getProductId() + " not found"));

                if (!Boolean.TRUE.equals(product.active())) {
                    throw new ServiceUnavailableException(
                            "Product " + itemReq.getProductId() + " is not available");
                }

                OrderItem item = OrderItem.builder()
                        .productId(product.id())
                        .productName(product.name())
                        .unitPrice(product.price())
                        .quantity(itemReq.getQuantity())
                        .build();

                order.addItem(item);
            }

            // Save order
            order = orderRepository.save(order);
            log.info("Created order {} in PENDING state", order.getId());

            // Execute saga
            order = sagaOrchestrator.executeCreateOrderSaga(order, authToken);

            // Update idempotency record
            idempotencyService.updateRecord(idempotencyKey, order.getId(), "COMPLETED", null);

            return toDTO(order);

        } catch (Exception e) {
            idempotencyService.updateRecord(idempotencyKey, null, "FAILED", e.getMessage());
            throw e;
        }
    }

    /**
     * Create order from cart contents.
     */
    @Transactional
    public OrderDTO createOrderFromCart(Long userId, String idempotencyKey,
                                        CreateOrderFromCartRequest request, String authToken) {
        log.info("Creating order from cart for user {}", userId);

        // Get cart items
        List<CartItemResponse> cartItems = cartClient.getCart(userId, authToken);

        if (cartItems.isEmpty()) {
            throw new EmptyCartException();
        }

        // Convert to order request
        List<OrderItemRequest> orderItems = cartItems.stream()
                .map(item -> OrderItemRequest.builder()
                        .productId(item.productId())
                        .quantity(item.quantity())
                        .build())
                .toList();

        CreateOrderRequest orderRequest = CreateOrderRequest.builder()
                .items(orderItems)
                .shippingAddress(request.getShippingAddress())
                .notes(request.getNotes())
                .build();

        return createOrder(userId, idempotencyKey, orderRequest, authToken);
    }

    @Transactional(readOnly = true)
    public OrderDTO getOrderById(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        // Verify ownership
        if (!order.getUserId().equals(userId)) {
            throw new OrderNotFoundException(orderId);
        }

        return toDTO(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getUserOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> getUserOrdersByStatus(Long userId, OrderStatus status, Pageable pageable) {
        return orderRepository.findByUserIdAndStatus(userId, status, pageable)
                .map(this::toDTO);
    }

    @Transactional
    public OrderDTO cancelOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if (!order.getUserId().equals(userId)) {
            throw new OrderNotFoundException(orderId);
        }

        if (!order.canBeCancelled()) {
            throw new OrderNotCancellableException(orderId, order.getStatus());
        }

        sagaOrchestrator.executeCancelOrderSaga(order);

        return toDTO(order);
    }

    /**
     * Generate unique idempotency key for client use.
     */
    public String generateIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    private OrderDTO toDTO(Order order) {
        List<OrderItemDTO> items = order.getItems().stream()
                .map(this::toItemDTO)
                .toList();

        return OrderDTO.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .notes(order.getNotes())
                .items(items)
                .createdAt(order.getCreatedAt())
                .completedAt(order.getCompletedAt())
                .failureReason(order.getFailureReason())
                .build();
    }

    private OrderItemDTO toItemDTO(OrderItem item) {
        return OrderItemDTO.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .build();
    }
}
