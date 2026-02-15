package com.example.inventory_service.interfaces.rest;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.inventory_service.application.dto.InventoryDTO;
import com.example.inventory_service.application.dto.ReservationRequest;
import com.example.inventory_service.application.dto.ReservationResult;
import com.example.inventory_service.application.service.InventoryApplicationService;
import com.example.inventory_service.interfaces.rest.dto.CreateInventoryRequest;
import com.microservices.common.dto.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Stock management APIs")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryApplicationService inventoryService;

    @PostMapping
    @Operation(summary = "Create inventory for a product")
    public ResponseEntity<ApiResponse<InventoryDTO>> create(@Valid @RequestBody CreateInventoryRequest request) {
        InventoryDTO inventory = inventoryService.create(
            request.getProductId(),
            request.getSku(),
            request.getQuantity(),
            request.getMinStockLevel()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Inventory created", inventory));
    }

    @GetMapping("/product/{productId}")
    @Operation(summary = "Get inventory by product ID")
    public ResponseEntity<ApiResponse<InventoryDTO>> getByProductId(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success("Inventory found",
            inventoryService.getByProductId(productId)));
    }

    @GetMapping("/sku/{sku}")
    @Operation(summary = "Get inventory by SKU")
    public ResponseEntity<ApiResponse<InventoryDTO>> getBySku(@PathVariable String sku) {
        return ResponseEntity.ok(ApiResponse.success("Inventory found",
            inventoryService.getBySku(sku)));
    }

    @PostMapping("/batch")
    @Operation(summary = "Get inventory for multiple products")
    public ResponseEntity<ApiResponse<List<InventoryDTO>>> getByProductIds(@RequestBody List<Long> productIds) {
        return ResponseEntity.ok(ApiResponse.success("Inventories found",
            inventoryService.getByProductIds(productIds)));
    }

    @GetMapping("/check/{productId}")
    @Operation(summary = "Check stock availability")
    public ResponseEntity<ApiResponse<Boolean>> checkAvailability(
        @PathVariable Long productId,
        @RequestParam Integer quantity
    ) {
        return ResponseEntity.ok(ApiResponse.success("Availability checked",
            inventoryService.checkAvailability(productId, quantity)));
    }

    @PostMapping("/reserve")
    @Operation(summary = "Reserve stock for an order")
    public ResponseEntity<ApiResponse<ReservationResult>> reserveStock(@Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Stock reserved",
            inventoryService.reserveStock(request)));
    }

    @PostMapping("/release")
    @Operation(summary = "Release reservation (order cancelled)")
    public ResponseEntity<ApiResponse<Void>> releaseReservation(
        @RequestParam String orderId,
        @RequestBody Map<Long, Integer> items
    ) {
        inventoryService.releaseReservation(orderId, items);
        return ResponseEntity.ok(ApiResponse.success("Reservation released", null));
    }

    @PostMapping("/confirm")
    @Operation(summary = "Confirm reservation (order completed)")
    public ResponseEntity<ApiResponse<Void>> confirmReservation(
        @RequestParam String orderId,
        @RequestBody Map<Long, Integer> items
    ) {
        inventoryService.confirmReservation(orderId, items);
        return ResponseEntity.ok(ApiResponse.success("Reservation confirmed", null));
    }

    @PostMapping("/add/{productId}")
    @Operation(summary = "Add stock (restock)")
    public ResponseEntity<ApiResponse<InventoryDTO>> addStock(
        @PathVariable Long productId,
        @RequestParam Integer quantity
    ) {
        return ResponseEntity.ok(ApiResponse.success("Stock added",
            inventoryService.addStock(productId, quantity)));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "Get items with low stock")
    public ResponseEntity<ApiResponse<List<InventoryDTO>>> getLowStockItems() {
        return ResponseEntity.ok(ApiResponse.success("Low stock items",
            inventoryService.getLowStockItems()));
    }
}
