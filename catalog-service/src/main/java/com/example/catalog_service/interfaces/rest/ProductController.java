package com.example.catalog_service.interfaces.rest;

import com.example.catalog_service.application.command.product.*;
import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.query.product.*;
import com.example.catalog_service.interfaces.rest.dto.CreateProductRequest;
import com.example.catalog_service.interfaces.rest.dto.UpdateProductRequest;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.CursorPage;
import com.microservices.common.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product management")
@RequiredArgsConstructor
public class ProductController {

    // Command Handlers
    private final CreateProductHandler createProductHandler;
    private final UpdateProductHandler updateProductHandler;
    private final DeleteProductHandler deleteProductHandler;

    // Query Handlers
    private final GetProductHandler getProductHandler;
    private final ListProductsHandler listProductsHandler;
    private final ListProductsCursorHandler listProductsCursorHandler;
    private final GetProductsByIdsHandler getProductsByIdsHandler;

    @PostMapping
    @Operation(summary = "Create product with variants")
    public ResponseEntity<ApiResponse<ProductDTO>> create(
        @Valid @RequestBody CreateProductRequest req,
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestHeader("Authorization") String authToken
    ) {
        var cmd = CreateProductCommand.builder()
            .name(req.getName())
            .description(req.getDesc())
            .categoryId(req.getCatId())
            .brand(req.getBrand())
            .thumbnail(req.getThumb())
            .images(req.getImages())
            .createdBy(user.getUserId())
            .authToken(authToken)
            .variants(req.getVariants() != null ? req.getVariants().stream()
                .map(v -> CreateProductCommand.VariantCmd.builder()
                    .sku(v.getSku())
                    .price(v.getPrice())
                    .cost(v.getCost())
                    .salePrice(v.getSalePrice())
                    .qty(v.getQty())
                    .img(v.getImg())
                    .weight(v.getWeight())
                    .attrs(v.getAttrs() != null ? v.getAttrs().stream()
                        .map(a -> CreateProductCommand.AttrCmd.builder()
                            .attrId(a.getAttrId())
                            .valId(a.getValId())
                            .valText(a.getValText())
                            .build())
                        .toList() : null)
                    .build())
                .toList() : null)
            .build();

        Long productId = createProductHandler.handle(cmd);

        // Get full product with variants
        var query = GetProductQuery.builder().productId(productId).build();
        ProductDTO product = getProductHandler.handle(query);

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Product created", product));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product info")
    public ResponseEntity<ApiResponse<ProductDTO>> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateProductRequest req,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        var cmd = UpdateProductCommand.builder()
            .productId(id)
            .name(req.getName())
            .description(req.getDesc())
            .categoryId(req.getCatId())
            .brand(req.getBrand())
            .thumbnail(req.getThumb())
            .images(req.getImages())
            .status(req.getStatus())
            .updatedBy(user.getUserId())
            .build();

        updateProductHandler.handle(cmd);

        var query = GetProductQuery.builder().productId(id).build();
        ProductDTO product = getProductHandler.handle(query);

        return ResponseEntity.ok(ApiResponse.success("Product updated", product));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID with variants")
    public ResponseEntity<ApiResponse<ProductDTO>> getById(@PathVariable Long id) {
        var query = GetProductQuery.builder().productId(id).build();
        return ResponseEntity.ok(ApiResponse.success(getProductHandler.handle(query)));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get product by slug")
    public ResponseEntity<ApiResponse<ProductDTO>> getBySlug(@PathVariable String slug) {
        var query = GetProductQuery.builder().slug(slug).build();
        return ResponseEntity.ok(ApiResponse.success(getProductHandler.handle(query)));
    }

    @GetMapping
    @Operation(summary = "List products (offset paginated)")
    public ResponseEntity<ApiResponse<Page<ProductDTO>>> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        var query = ListProductsQuery.builder().page(page).size(size).build();
        return ResponseEntity.ok(ApiResponse.success(listProductsHandler.handle(query)));
    }

    /**
     * Cursor pagination — list product ACTIVE, ordered by id ASC.
     * Tối ưu cho infinite scroll / load more khi data lớn (>100k products).
     */
    @GetMapping("/feed")
    @Operation(summary = "List products (cursor pagination)")
    public ResponseEntity<ApiResponse<CursorPage<ProductDTO>>> listByCursor(
        @RequestParam(required = false) Long cursor,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.success(listProductsCursorHandler.handle(cursor, size)));
    }

    @GetMapping("/cat/{catId}")
    @Operation(summary = "List products by category")
    public ResponseEntity<ApiResponse<Page<ProductDTO>>> listByCat(
        @PathVariable Long catId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        var query = ListProductsQuery.builder().categoryId(catId).page(page).size(size).build();
        return ResponseEntity.ok(ApiResponse.success(listProductsHandler.handle(query)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products")
    public ResponseEntity<ApiResponse<Page<ProductDTO>>> search(
        @RequestParam String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        var query = ListProductsQuery.builder().search(q).page(page).size(size).build();
        return ResponseEntity.ok(ApiResponse.success(listProductsHandler.handle(query)));
    }

    @PostMapping("/batch")
    @Operation(summary = "Get products by IDs")
    public ResponseEntity<ApiResponse<List<ProductDTO>>> getByIds(@RequestBody List<Long> ids) {
        var query = GetProductsByIdsQuery.builder().productIds(ids).build();
        return ResponseEntity.ok(ApiResponse.success(getProductsByIdsHandler.handle(query)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete product (sets status to DELETED)")
    public ResponseEntity<ApiResponse<Void>> delete(
        @PathVariable Long id,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        var cmd = DeleteProductCommand.builder()
            .productId(id)
            .deletedBy(user != null ? user.getUserId() : null)
            .build();
        deleteProductHandler.handle(cmd);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }
}
