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
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderApplicationService {

    /** Return window: customer must request a return within this many days of delivery. */
    private static final int RETURN_WINDOW_DAYS = 30;

    /** Maximum quantity allowed per line item to prevent abuse. */
    private static final int MAX_ITEM_QUANTITY = 999;

    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final IdempotencyService idempotencyService;
    private final OrderSagaOrchestrator sagaOrchestrator;
    private final ProductServiceClient productClient;
    private final CartServiceClient cartClient;
    private final ObjectMapper objectMapper;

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
                // Fix 2: explicit quantity range guard (DTO @Min/@Max covers API entry; this
                // covers programmatic calls that bypass bean-validation)
                int qty = itemReq.getQuantity() != null ? itemReq.getQuantity() : 0;
                if (qty < 1 || qty > MAX_ITEM_QUANTITY) {
                    throw new ServiceUnavailableException(
                            "Quantity for product " + itemReq.getProductId()
                                    + " must be between 1 and " + MAX_ITEM_QUANTITY);
                }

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

    // ---------------------------------------------------------------------------
    // Return request operations
    // ---------------------------------------------------------------------------

    /**
     * Submit a return request for a delivered order.
     *
     * <p>Validates:
     * <ul>
     *   <li>Order belongs to the requesting user</li>
     *   <li>Order is in DELIVERED status</li>
     *   <li>Return window has not elapsed (30 days from delivery — fix 5)</li>
     *   <li>No duplicate PENDING return already exists for this order (fix 6)</li>
     *   <li>Requested refund amount does not exceed the order total (fix 3)</li>
     * </ul>
     */
    @Transactional
    public ReturnRequestDTO requestReturn(Long userId, Long orderId,
                                          CreateReturnRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        // Ownership check
        if (!order.getUserId().equals(userId)) {
            throw new OrderNotFoundException(orderId);
        }

        // Must be delivered before a return can be requested
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new ServiceUnavailableException(
                    "Order " + orderId + " is not in DELIVERED status");
        }

        // Fix 5: use deliveredAt (not updatedAt) for the return-window check
        LocalDateTime deliveredAt = order.getDeliveredAt();
        if (deliveredAt == null) {
            // Defensive: deliveredAt should always be set by markDelivered()
            throw new ServiceUnavailableException(
                    "Order " + orderId + " delivery timestamp is missing; cannot process return");
        }
        if (deliveredAt.plusDays(RETURN_WINDOW_DAYS).isBefore(LocalDateTime.now())) {
            throw new ServiceUnavailableException(
                    "Return window of " + RETURN_WINDOW_DAYS + " days has expired for order " + orderId);
        }

        // Fix 6: prevent duplicate PENDING return request for the same order
        List<ReturnRequest> pendingReturns = returnRequestRepository
                .findByOrderIdAndStatus(orderId, ReturnRequest.ReturnStatus.PENDING);
        if (!pendingReturns.isEmpty()) {
            throw new ServiceUnavailableException(
                    "A pending return request already exists for order " + orderId);
        }

        // Fix 3: refund amount must not exceed the order total
        if (request.getRefundAmount() != null
                && request.getRefundAmount().compareTo(order.getTotalAmount()) > 0) {
            throw new ServiceUnavailableException(
                    "Refund amount exceeds order total");
        }

        // Build and persist the return request
        String imagesJson = toJson(request.getImages());
        ReturnRequest returnRequest = ReturnRequest.builder()
                .orderId(orderId)
                .userId(userId)
                .reason(request.getReason())
                .returnType(request.getReturnType())
                .refundAmount(request.getRefundAmount())
                .images(imagesJson)
                .status(ReturnRequest.ReturnStatus.PENDING)
                .build();

        returnRequest = returnRequestRepository.save(returnRequest);
        log.info("Return request {} created for order {} by user {}", returnRequest.getId(), orderId, userId);

        return toReturnDTO(returnRequest);
    }

    /**
     * Retrieve a single return request, verifying it belongs to the requesting user.
     *
     * <p>Fix 4: accepts userId so the caller cannot view another user's return request.
     */
    @Transactional(readOnly = true)
    public ReturnRequestDTO getReturnRequestById(Long userId, Long returnRequestId) {
        ReturnRequest returnRequest = returnRequestRepository.findById(returnRequestId)
                .orElseThrow(() -> new ReturnRequestNotFoundException(returnRequestId));

        // Fix 4: enforce that the caller owns this return request
        if (!returnRequest.getUserId().equals(userId)) {
            throw new ReturnRequestNotFoundException(returnRequestId);
        }

        return toReturnDTO(returnRequest);
    }

    /** List all return requests belonging to the requesting user. */
    @Transactional(readOnly = true)
    public Page<ReturnRequestDTO> getUserReturnRequests(Long userId, Pageable pageable) {
        return returnRequestRepository.findByUserId(userId, pageable)
                .map(this::toReturnDTO);
    }

    /**
     * Generate unique idempotency key for client use.
     */
    public String generateIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    /**
     * Returns true when the user has at least one DELIVERED or CONFIRMED order
     * containing the given product. Called by review-service to verify purchase eligibility.
     *
     * @param userId    the user to check
     * @param productId the product to verify (Long, matching OrderItem.productId)
     */
    public boolean hasUserPurchasedProduct(Long userId, Long productId) {
        Set<OrderStatus> eligibleStatuses = Set.of(OrderStatus.DELIVERED, OrderStatus.CONFIRMED);
        return orderRepository.existsByUserIdAndProductIdAndStatusIn(userId, productId, eligibleStatuses);
    }

    // ---------------------------------------------------------------------------
    // Mapping helpers
    // ---------------------------------------------------------------------------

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

    private ReturnRequestDTO toReturnDTO(ReturnRequest rr) {
        List<String> images = fromJson(rr.getImages());
        return ReturnRequestDTO.builder()
                .id(rr.getId())
                .orderId(rr.getOrderId())
                .userId(rr.getUserId())
                .reason(rr.getReason())
                .returnType(rr.getReturnType())
                .status(rr.getStatus())
                .refundAmount(rr.getRefundAmount())
                .adminNote(rr.getAdminNote())
                .images(images)
                .createdAt(rr.getCreatedAt())
                .updatedAt(rr.getUpdatedAt())
                .build();
    }

    /** Serialise list of image URLs to JSON string for storage in TEXT column. */
    private String toJson(List<String> images) {
        if (images == null || images.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(images);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialise images list: {}", e.getMessage());
            return null;
        }
    }

    /** Deserialise image URLs from JSON column back to a list. */
    @SuppressWarnings("unchecked")
    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, List.class);
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialise images JSON: {}", e.getMessage());
            return List.of();
        }
    }
}
