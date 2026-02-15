package com.example.order_service.application;

import com.example.order_service.application.dto.*;
import com.example.order_service.application.service.OrderApplicationService;
import com.example.order_service.domain.OrderStatus;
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

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order Management API")
public class OrderController {

    private final OrderApplicationService orderService;

    @PostMapping
    @Operation(summary = "Create new order",
               description = "Creates order with idempotency key to prevent duplicates")
    public ResponseEntity<OrderDTO> createOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            HttpServletRequest httpRequest) {

        // Generate idempotency key if not provided
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            idempotencyKey = orderService.generateIdempotencyKey();
        }

        String authToken = extractToken(httpRequest);
        OrderDTO order = orderService.createOrder(
                user.getUserId(), idempotencyKey, request, authToken);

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
            idempotencyKey = orderService.generateIdempotencyKey();
        }

        String authToken = extractToken(httpRequest);
        OrderDTO order = orderService.createOrderFromCart(
                user.getUserId(), idempotencyKey, request, authToken);

        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<OrderDTO> getOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrderById(user.getUserId(), orderId));
    }

    @GetMapping
    @Operation(summary = "Get user's orders")
    public ResponseEntity<Page<OrderDTO>> getUserOrders(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(orderService.getUserOrders(user.getUserId(), pageable));
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Get user's orders by status")
    public ResponseEntity<Page<OrderDTO>> getOrdersByStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable OrderStatus status,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(
                orderService.getUserOrdersByStatus(user.getUserId(), status, pageable));
    }

    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "Cancel order")
    public ResponseEntity<OrderDTO> cancelOrder(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.cancelOrder(user.getUserId(), orderId));
    }

    @GetMapping("/idempotency-key")
    @Operation(summary = "Generate idempotency key",
               description = "Get a unique idempotency key for order creation")
    public ResponseEntity<Map<String, String>> generateIdempotencyKey() {
        String key = orderService.generateIdempotencyKey();
        return ResponseEntity.ok(Map.of("idempotencyKey", key));
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
