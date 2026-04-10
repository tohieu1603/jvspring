package com.example.search_service.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.search_service.dto.IndexProductRequest;
import com.example.search_service.dto.SearchRequest;
import com.example.search_service.service.SearchApplicationService;
import com.example.search_service.entity.ProductDocument;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Search", description = "Product search and indexing endpoints")
public class SearchController {

    private final SearchApplicationService searchApplicationService;

    /**
     * POST /api/search — full-text search with body (public)
     */
    @PostMapping
    @Operation(summary = "Search products (POST)", description = "Full-text search with body filters")
    public ResponseEntity<ApiResponse<PageResponse<ProductDocument>>> search(
            @Valid @RequestBody SearchRequest request) {
        log.debug("Search request received query='{}'", request.getQuery());
        PageResponse<ProductDocument> result = searchApplicationService.searchProducts(request);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/search?q=iPhone&brand=Apple&minPrice=10000000&maxPrice=50000000&page=0&size=20
     */
    @GetMapping
    @Operation(summary = "Search products (GET)", description = "Full-text search with query params")
    public ResponseEntity<ApiResponse<PageResponse<ProductDocument>>> searchGet(
            @RequestParam(value = "q", required = false, defaultValue = "") String query,
            @RequestParam(value = "brand", required = false) String brand,
            @RequestParam(value = "categoryId", required = false) String categoryId,
            @RequestParam(value = "minPrice", required = false) Double minPrice,
            @RequestParam(value = "maxPrice", required = false) Double maxPrice,
            @RequestParam(value = "status", required = false, defaultValue = "ACTIVE") String status,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        SearchRequest request = SearchRequest.builder()
                .query(query).brand(brand).categoryId(categoryId)
                .minPrice(minPrice).maxPrice(maxPrice).status(status)
                .sortBy(sortBy).page(page).size(size).build();
        PageResponse<ProductDocument> result = searchApplicationService.searchProducts(request);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * GET /api/search/suggest?q=xxx — autocomplete suggestions (public)
     */
    @GetMapping("/suggest")
    @Operation(summary = "Get search suggestions", description = "Autocomplete suggestions based on product names")
    public ResponseEntity<ApiResponse<List<String>>> suggest(
            @RequestParam("q") String query,
            @RequestParam(value = "size", defaultValue = "10") @Min(1) @Max(20) int size) {
        List<String> suggestions = searchApplicationService.getSuggestions(query, size);
        return ResponseEntity.ok(ApiResponse.success(suggestions));
    }

    /**
     * POST /api/search/index — index a product (ADMIN/SYSTEM)
     */
    @PostMapping("/index")
    @PreAuthorize("hasAnyRole('ADMIN', 'SYSTEM')")
    @Operation(summary = "Index a product", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<ProductDocument>> indexProduct(
            @Valid @RequestBody IndexProductRequest request) {
        log.debug("Index product request id={}", request.getId());
        ProductDocument doc = searchApplicationService.indexProduct(request);
        return ResponseEntity.ok(ApiResponse.success("Product indexed successfully", doc));
    }

    /**
     * DELETE /api/search/index/{productId} — remove from index (ADMIN/SYSTEM)
     */
    @DeleteMapping("/index/{productId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SYSTEM')")
    @Operation(summary = "Remove product from index", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Void>> removeFromIndex(@PathVariable String productId) {
        log.debug("Remove product from index id={}", productId);
        searchApplicationService.removeProduct(productId);
        return ResponseEntity.ok(ApiResponse.success("Product removed from index", null));
    }

    /**
     * POST /api/search/index/bulk — bulk reindex (ADMIN/SYSTEM)
     */
    @PostMapping("/index/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'SYSTEM')")
    @Operation(summary = "Bulk reindex products", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<ApiResponse<Integer>> bulkIndex(
            @Valid @RequestBody List<@Valid IndexProductRequest> requests) {
        log.debug("Bulk index request count={}", requests.size());
        int count = searchApplicationService.reindexAll(requests);
        return ResponseEntity.ok(ApiResponse.success("Bulk indexing complete", count));
    }
}
