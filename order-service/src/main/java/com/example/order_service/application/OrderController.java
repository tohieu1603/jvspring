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

        ReturnRequestDTO result = orderService.requestReturn(user.getUserId(), orderId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    /**
     * Get a specific return request by ID.
     *
     * Fix 4: @AuthenticationPrincipal is injected so the service can verify ownership —
     * a user can only view their own return requests.
     */
    @GetMapping("/returns/{returnRequestId}")
    @Operation(summary = "Get return request by ID",
               description = "Returns the return request only if it belongs to the authenticated user")
    public ResponseEntity<ReturnRequestDTO> getReturnById(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long returnRequestId) {

        ReturnRequestDTO result = orderService.getReturnRequestById(user.getUserId(), returnRequestId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/returns")
    @Operation(summary = "List user's return requests")
    public ResponseEntity<Page<ReturnRequestDTO>> getUserReturns(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PageableDefault(size = 10, sort = "createdAt",
                           direction = Sort.Direction.DESC) Pageable pageable) {

        Page<ReturnRequestDTO> page = orderService.getUserReturnRequests(user.getUserId(), pageable);
        return ResponseEntity.ok(page);
    }

    /**
     * Purchase verification endpoint for review-service.
     * Returns true if the user has at least one DELIVERED or CONFIRMED order
     * containing the given product. Callable without auth (service-to-service).
     *
     * @param userId    the user ID to check
     * @param productId the product ID to verify
     */
    @GetMapping("/exists")
    @Operation(summary = "Check if user purchased a product",
               description = "Used by review-service to verify purchase eligibility before allowing a review")
    public ResponseEntity<Boolean> hasUserPurchasedProduct(
            @RequestParam Long userId,
            @RequestParam Long productId) {
        boolean result = orderService.hasUserPurchasedProduct(userId, productId);
        return ResponseEntity.ok(result);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
