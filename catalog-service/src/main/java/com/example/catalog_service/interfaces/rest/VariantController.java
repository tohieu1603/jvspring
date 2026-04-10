package com.example.catalog_service.interfaces.rest;

import com.example.catalog_service.application.command.variant.*;
import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.application.query.variant.*;
import com.example.catalog_service.interfaces.rest.dto.CreateVariantRequest;
import com.example.catalog_service.interfaces.rest.dto.UpdateVariantRequest;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/variants")
@Tag(name = "Variants", description = "Product variants (SKU) management")
@RequiredArgsConstructor
public class VariantController {

    // Command Handlers
    private final CreateVariantHandler createVariantHandler;
    private final UpdateVariantHandler updateVariantHandler;
    private final UpdateStockHandler updateStockHandler;
    private final DeleteVariantHandler deleteVariantHandler;

    // Query Handlers
    private final GetVariantHandler getVariantHandler;
    private final ListVariantsByProductHandler listVariantsByProductHandler;

    @PostMapping("/product/{prodId}")
    @Operation(summary = "Add variant to product")
    public ResponseEntity<ApiResponse<VariantDTO>> create(
        @PathVariable Long prodId,
        @Valid @RequestBody CreateVariantRequest req
    ) {
        var cmd = CreateVariantCommand.builder()
            .productId(prodId)
            .sku(req.getSku())
            .price(req.getPrice())
            .cost(req.getCost())
            .salePrice(req.getSalePrice())
            .qty(req.getQty())
            .img(req.getImg())
            .weight(req.getWeight())
            .attrs(req.getAttrs() != null ? req.getAttrs().stream()
                .map(a -> CreateVariantCommand.AttrCmd.builder()
                    .attrId(a.getAttrId())
                    .valId(a.getValId())
                    .valText(a.getValText())
                    .build())
                .toList() : null)
            .build();

        Long variantId = createVariantHandler.handle(cmd);

        var query = GetVariantQuery.builder().variantId(variantId).build();
        VariantDTO variant = getVariantHandler.handle(query);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Variant created", variant));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update variant")
    public ResponseEntity<ApiResponse<VariantDTO>> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateVariantRequest req
    ) {
        var cmd = UpdateVariantCommand.builder()
            .variantId(id)
            .price(req.getPrice())
            .cost(req.getCost())
            .salePrice(req.getSalePrice())
            .qty(req.getQty())
            .img(req.getImg())
            .weight(req.getWeight())
            .status(req.getStatus())
            .build();

        updateVariantHandler.handle(cmd);

        var query = GetVariantQuery.builder().variantId(id).build();
        VariantDTO variant = getVariantHandler.handle(query);

        return ResponseEntity.ok(ApiResponse.success("Variant updated", variant));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get variant by ID")
    public ResponseEntity<ApiResponse<VariantDTO>> getById(@PathVariable Long id) {
        var query = GetVariantQuery.builder().variantId(id).build();
        return ResponseEntity.ok(ApiResponse.success(getVariantHandler.handle(query)));
    }

    @GetMapping("/sku/{sku}")
    @Operation(summary = "Get variant by SKU")
    public ResponseEntity<ApiResponse<VariantDTO>> getBySku(@PathVariable String sku) {
        var query = GetVariantQuery.builder().sku(sku).build();
        return ResponseEntity.ok(ApiResponse.success(getVariantHandler.handle(query)));
    }

    @GetMapping("/product/{prodId}")
    @Operation(summary = "List variants by product")
    public ResponseEntity<ApiResponse<List<VariantDTO>>> listByProduct(@PathVariable Long prodId) {
        var query = ListVariantsByProductQuery.builder().productId(prodId).build();
        return ResponseEntity.ok(ApiResponse.success(listVariantsByProductHandler.handle(query)));
    }

    @PatchMapping("/{id}/stock")
    @Operation(summary = "Update stock (delta: +10 or -5)")
    public ResponseEntity<ApiResponse<VariantDTO>> updateStock(
        @PathVariable Long id,
        @RequestParam int delta
    ) {
        var cmd = UpdateStockCommand.builder().variantId(id).delta(delta).build();
        updateStockHandler.handle(cmd);

        var query = GetVariantQuery.builder().variantId(id).build();
        VariantDTO variant = getVariantHandler.handle(query);

        return ResponseEntity.ok(ApiResponse.success("Stock updated", variant));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete variant (sets status to INACTIVE)")
    public ResponseEntity<ApiResponse<Void>> delete(
        @PathVariable Long id,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        var cmd = DeleteVariantCommand.builder()
            .variantId(id)
            .deletedBy(user != null ? user.getUserId() : null)
            .build();
        deleteVariantHandler.handle(cmd);
        return ResponseEntity.ok(ApiResponse.success("Variant deleted", null));
    }
}
