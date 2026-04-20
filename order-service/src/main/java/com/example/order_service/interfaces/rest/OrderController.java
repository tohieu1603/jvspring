package com.example.order_service.interfaces.rest;

import com.example.order_service.application.command.*;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.application.query.*;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.interfaces.rest.dto.CreateOrderFromCartRequest;
import com.example.order_service.interfaces.rest.dto.CreateOrderRequest;
import com.example.order_service.interfaces.rest.dto.CreateReturnRequest;
import com.microservices.common.dto.CursorPage;
import com.microservices.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order Management API")
public class OrderController {

    private final CreateOrderCommandHandler createOrderCommandHandler;
    private final CreateOrderFromCartCommandHandler createOrderFromCartCommandHandler;
    private final CancelOrderCommandHandler cancelOrderCommandHandler;
    private final RequestReturnCommandHandler requestReturnCommandHandler;
    private final GetOrderByIdQueryHandler getOrderByIdQueryHandler;
    private final GetOrderByIdInternalQueryHandler getOrderByIdInternalQueryHandler;
    private final ListOrdersByUserQueryHandler listOrdersByUserQueryHandler;
    private final ListOrdersCursorQueryHandler listOrdersCursorQueryHandler;
    private final ListOrdersByStatusQueryHandler listOrdersByStatusQueryHandler;
    private final GetReturnRequestByIdQueryHandler getReturnRequestByIdQueryHandler;
    private final ListUserReturnRequestsQueryHandler listUserReturnRequestsQueryHandler;
    private final HasUserPurchasedProductQueryHandler hasUserPurchasedProductQueryHandler;

    @PostMapping
    @Operation(summary = "Create new order",
               description = "Creates order with idempotency key to prevent duplicates")
    public ResponseEntity<OrderDTO> createOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            HttpServletRequest httpRequest) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = UUID.randomUUID().toString();
        }

        OrderDTO order = createOrderCommandHandler.handle(new CreateOrderCommand(
                user.getUserId(), idempotencyKey, request, extractToken(httpRequest)));

        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @PostMapping("/from-cart")
    @Operation(summary = "Create order from cart",
               description = "Creates order from current cart contents")
    public ResponseEntity<OrderDTO> createOrderFromCart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderFromCartRequest request,
            HttpServletRequest httpRequest) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = UUID.randomUUID().toString();
        }

        OrderDTO order = createOrderFromCartCommandHandler.handle(new CreateOrderFromCartCommand(
                user.getUserId(), idempotencyKey, request, extractToken(httpRequest)));

        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<OrderDTO> getOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(getOrderByIdQueryHandler.handle(
                new GetOrderByIdQuery(user.getUserId(), orderId)));
    }

    @GetMapping("/{orderId}/internal")
    @Operation(summary = "Internal: Get order without auth (service-to-service)")
    public ResponseEntity<OrderDTO> getOrderInternal(@PathVariable Long orderId) {
        return ResponseEntity.ok(getOrderByIdInternalQueryHandler.handle(
                new GetOrderByIdInternalQuery(orderId)));
    }

    @GetMapping
    @Operation(summary = "Get user's orders (offset paginated)")
    public ResponseEntity<Page<OrderDTO>> getUserOrders(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(listOrdersByUserQueryHandler.handle(
                new ListOrdersByUserQuery(user.getUserId(), pageable)));
    }

    @GetMapping("/feed")
    @Operation(summary = "Get user's orders (cursor pagination, newest first)")
    public ResponseEntity<CursorPage<OrderDTO>> getUserOrdersByCursor(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(listOrdersCursorQueryHandler.handle(
                new ListOrdersCursorQuery(user.getUserId(), cursor, size)));
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Get user's orders by status")
    public ResponseEntity<Page<OrderDTO>> getOrdersByStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable OrderStatus status,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(listOrdersByStatusQueryHandler.handle(
                new ListOrdersByStatusQuery(user.getUserId(), status, pageable)));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel order")
    public ResponseEntity<OrderDTO> cancelOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(cancelOrderCommandHandler.handle(
                new CancelOrderCommand(user.getUserId(), orderId)));
    }

    @GetMapping("/idempotency-key")
    @Operation(summary = "Generate idempotency key",
               description = "Get a unique idempotency key for order creation")
    public ResponseEntity<Map<String, String>> generateIdempotencyKey() {
        return ResponseEntity.ok(Map.of("idempotencyKey", UUID.randomUUID().toString()));
    }

    // ---------------------------------------------------------------------------
    // Return request endpoints
    // ---------------------------------------------------------------------------

    @PostMapping("/{orderId}/returns")
    @Operation(summary = "Request a return",
               description = "Submit a return request for a delivered order within the return window")
    public ResponseEntity<ReturnRequestDTO> requestReturn(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long orderId,
            @Valid @RequestBody CreateReturnRequest request) {

        ReturnRequestDTO result = requestReturnCommandHandler.handle(
                new RequestReturnCommand(user.getUserId(), orderId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/returns/{returnRequestId}")
    @Operation(summary = "Get return request by ID",
               description = "Returns the return request only if it belongs to the authenticated user")
    public ResponseEntity<ReturnRequestDTO> getReturnById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long returnRequestId) {

        return ResponseEntity.ok(getReturnRequestByIdQueryHandler.handle(
                new GetReturnRequestByIdQuery(user.getUserId(), returnRequestId)));
    }

    @GetMapping("/returns")
    @Operation(summary = "List user's return requests")
    public ResponseEntity<Page<ReturnRequestDTO>> getUserReturns(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {

        return ResponseEntity.ok(listUserReturnRequestsQueryHandler.handle(
                new ListUserReturnRequestsQuery(user.getUserId(), pageable)));
    }

    @GetMapping("/exists")
    @Operation(summary = "Check if user purchased a product",
               description = "Used by review-service to verify purchase eligibility before allowing a review")
    public ResponseEntity<Boolean> hasUserPurchasedProduct(
            @RequestParam Long userId,
            @RequestParam Long productId) {
        return ResponseEntity.ok(hasUserPurchasedProductQueryHandler.handle(
                new HasUserPurchasedProductQuery(userId, productId)));
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
