package com.example.flash_sale_service.controller;

import com.example.flash_sale_service.service.FlashSaleApplicationService;
import com.example.flash_sale_service.dto.AvailabilityResponse;
import com.example.flash_sale_service.dto.CreateFlashSaleRequest;
import com.example.flash_sale_service.dto.FlashSaleDTO;
import com.example.flash_sale_service.dto.ParticipateResponse;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/flash-sales")
@RequiredArgsConstructor
public class FlashSaleController {

    private final FlashSaleApplicationService flashSaleService;

    // ADMIN: create sale
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FlashSaleDTO>> createSale(
            @Valid @RequestBody CreateFlashSaleRequest request) {
        FlashSaleDTO dto = flashSaleService.createSale(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Flash sale created", dto));
    }

    // PUBLIC: list active sales
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<PageResponse<FlashSaleDTO>>> listActiveSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<FlashSaleDTO> result = flashSaleService.listActiveSales(page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    // PUBLIC: get sale by id
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FlashSaleDTO>> getSale(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.getSale(id)));
    }

    // PUBLIC: check availability
    @GetMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> checkAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(flashSaleService.checkAvailability(id)));
    }

    // AUTH: participate in sale
    @PostMapping("/{id}/participate")
    public ResponseEntity<ApiResponse<ParticipateResponse>> participate(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        ParticipateResponse response = flashSaleService.participate(id, currentUser.getUserId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    // ADMIN: activate sale
    @PostMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FlashSaleDTO>> activateSale(@PathVariable Long id) {
        FlashSaleDTO dto = flashSaleService.activateSale(id);
        return ResponseEntity.ok(ApiResponse.success("Flash sale activated", dto));
    }

    // ADMIN: end sale
    @PostMapping("/{id}/end")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FlashSaleDTO>> endSale(@PathVariable Long id) {
        FlashSaleDTO dto = flashSaleService.endSale(id);
        return ResponseEntity.ok(ApiResponse.success("Flash sale ended", dto));
    }

    // ADMIN: cancel sale
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FlashSaleDTO>> cancelSale(@PathVariable Long id) {
        FlashSaleDTO dto = flashSaleService.cancelSale(id);
        return ResponseEntity.ok(ApiResponse.success("Flash sale cancelled", dto));
    }

    // ADMIN: list all sales
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<FlashSaleDTO>>> listAllSales(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PageResponse<FlashSaleDTO> result = flashSaleService.listAllSales(page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
