package com.example.voucher_service.controller;

import com.example.voucher_service.service.VoucherApplicationService;
import com.example.voucher_service.dto.ApplyVoucherResponse;
import com.example.voucher_service.dto.CreateVoucherRequest;
import com.example.voucher_service.dto.ReleaseVoucherRequest;
import com.example.voucher_service.dto.UpdateVoucherRequest;
import com.example.voucher_service.dto.ValidateVoucherRequest;
import com.example.voucher_service.dto.VoucherDTO;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/vouchers")
@RequiredArgsConstructor
public class VoucherController {

    private final VoucherApplicationService voucherService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VoucherDTO>> createVoucher(
            @Valid @RequestBody CreateVoucherRequest request) {
        VoucherDTO dto = voucherService.createVoucher(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Voucher created", dto));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<VoucherDTO>>> listVouchers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<VoucherDTO> result = voucherService.listVouchers(page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<PageResponse<VoucherDTO>>> listActiveVouchers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<VoucherDTO> result = voucherService.listActiveVouchers(page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<VoucherDTO>> getVoucher(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getVoucher(id)));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<ApiResponse<VoucherDTO>> getVoucherByCode(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success(voucherService.getVoucherByCode(code)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VoucherDTO>> updateVoucher(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVoucherRequest request) {
        VoucherDTO dto = voucherService.updateVoucher(id, request);
        return ResponseEntity.ok(ApiResponse.success("Voucher updated", dto));
    }

    @DeleteMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<VoucherDTO>> deactivateVoucher(@PathVariable Long id) {
        VoucherDTO dto = voucherService.deactivateVoucher(id);
        return ResponseEntity.ok(ApiResponse.success("Voucher deactivated", dto));
    }

    /**
     * Validate and apply a voucher to an order.
     * Requires userId and orderId in the request for per-user limit enforcement
     * and idempotent release support.
     */
    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<ApplyVoucherResponse>> validateAndApply(
            @Valid @RequestBody ValidateVoucherRequest request) {
        ApplyVoucherResponse response = voucherService.validateAndApply(
                request.getCode(),
                request.getOrderAmount(),
                request.getUserId(),
                request.getOrderId(),
                request.getProductIds());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Release a previously applied voucher (e.g. on order cancellation).
     * Idempotent: if the usage record for orderId does not exist, the call is a no-op.
     */
    @PostMapping("/release")
    public ResponseEntity<ApiResponse<Void>> releaseVoucher(
            @Valid @RequestBody ReleaseVoucherRequest request) {
        voucherService.releaseVoucher(request.getCode(), request.getOrderId());
        return ResponseEntity.ok(ApiResponse.success("Voucher released", null));
    }
}
