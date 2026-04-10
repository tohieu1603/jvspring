package com.example.payment_service.interfaces.rest;

import com.example.payment_service.application.PaymentApplicationService;
import com.example.payment_service.application.dto.*;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Payment management")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentApplicationService paymentService;

    @PostMapping
    @Operation(summary = "Initiate a new payment")
    public ResponseEntity<ApiResponse<PaymentDTO>> initiatePayment(
            @Valid @RequestBody InitiatePaymentRequest request,
            @AuthenticationPrincipal AuthenticatedUser user) {
        PaymentDTO dto = paymentService.initiatePayment(user.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment initiated", dto));
    }

    /**
     * Get payment by ID.
     *
     * Authorization (fix #5): regular users can only retrieve their own payments;
     * ADMIN role holders can retrieve any payment.
     * The isAdmin flag is derived from the JWT-authenticated principal so the
     * service layer gets a clean boolean rather than a Spring Security object.
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentDTO>> getPayment(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        boolean isAdmin = user.hasRole("ROLE_ADMIN") || user.hasRole("ADMIN");
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPayment(id, user.getUserId(), isAdmin)));
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment by order ID")
    public ResponseEntity<ApiResponse<PaymentDTO>> getPaymentByOrder(@PathVariable String orderId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPaymentByOrder(orderId)));
    }

    @GetMapping("/my")
    @Operation(summary = "Get my payments (paginated)")
    public ResponseEntity<ApiResponse<PageResponse<PaymentDTO>>> getMyPayments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<PaymentDTO> result = paymentService.getMyPayments(user.getUserId(), page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm payment (PENDING -> PAID)")
    public ResponseEntity<ApiResponse<PaymentDTO>> confirmPayment(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ConfirmPaymentRequest request) {
        PaymentDTO dto = paymentService.confirmPayment(id, user.getUserId(), request.getTransactionId());
        return ResponseEntity.ok(ApiResponse.success("Payment confirmed", dto));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel payment (PENDING/FAILED -> CANCELLED)")
    public ResponseEntity<ApiResponse<PaymentDTO>> cancelPayment(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        PaymentDTO dto = paymentService.cancelPayment(id, user.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Payment cancelled", dto));
    }

    @PostMapping("/{id}/refund")
    @Operation(summary = "Request refund (PAID -> REFUND_REQUESTED)")
    public ResponseEntity<ApiResponse<PaymentDTO>> requestRefund(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody RefundRequest request) {
        PaymentDTO dto = paymentService.requestRefund(id, user.getUserId(), request.getReason());
        return ResponseEntity.ok(ApiResponse.success("Refund requested", dto));
    }

    /**
     * Process refund — admin only (REFUND_REQUESTED -> REFUNDED).
     * refundAmount in the request body is optional; omitting it triggers a full refund.
     */
    @PostMapping("/{id}/process-refund")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Process refund (REFUND_REQUESTED -> REFUNDED) — Admin only")
    public ResponseEntity<ApiResponse<PaymentDTO>> processRefund(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RefundRequest request) {
        java.math.BigDecimal refundAmount = (request != null) ? request.getRefundAmount() : null;
        PaymentDTO dto = paymentService.processRefund(id, refundAmount);
        return ResponseEntity.ok(ApiResponse.success("Refund processed", dto));
    }
}
