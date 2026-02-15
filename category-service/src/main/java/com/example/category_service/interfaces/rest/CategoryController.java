package com.example.category_service.interfaces.rest;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.example.category_service.application.dto.CategoryDTO;
import com.example.category_service.application.service.CategoryApplicationService;
import com.example.category_service.interfaces.rest.dto.CreateCategoryRequest;
import com.example.category_service.interfaces.rest.dto.UpdateCategoryRequest;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Category management APIs")
@SecurityRequirement(name = "bearerAuth")
public class CategoryController {

    private final CategoryApplicationService categoryService;

    public CategoryController(CategoryApplicationService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @Operation(summary = "Create a new category")
    public ResponseEntity<ApiResponse<CategoryDTO>> create(
        @Valid @RequestBody CreateCategoryRequest request,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        CategoryDTO category = categoryService.create(
            request.getName(),
            request.getDescription(),
            request.getParentId(),
            request.getSortOrder(),
            user.getUserId()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Category created successfully", category));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category")
    public ResponseEntity<ApiResponse<CategoryDTO>> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateCategoryRequest request,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        CategoryDTO category = categoryService.update(
            id,
            request.getName(),
            request.getDescription(),
            request.getParentId(),
            request.getSortOrder(),
            user.getUserId()
        );

        return ResponseEntity.ok(ApiResponse.success("Category updated successfully", category));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID")
    public ResponseEntity<ApiResponse<CategoryDTO>> getById(@PathVariable Long id) {
        CategoryDTO category = categoryService.getById(id);
        return ResponseEntity.ok(ApiResponse.success("Category retrieved successfully", category));
    }

    @GetMapping
    @Operation(summary = "Get all categories")
    public ResponseEntity<ApiResponse<List<CategoryDTO>>> getAll(
        @RequestParam(required = false, defaultValue = "false") boolean activeOnly
    ) {
        List<CategoryDTO> categories = activeOnly
            ? categoryService.getAllActive()
            : categoryService.getAll();

        return ResponseEntity.ok(ApiResponse.success("Categories retrieved successfully", categories));
    }

    @GetMapping("/children")
    @Operation(summary = "Get child categories by parent ID")
    public ResponseEntity<ApiResponse<List<CategoryDTO>>> getByParentId(
        @RequestParam(required = false) Long parentId
    ) {
        List<CategoryDTO> categories = categoryService.getByParentId(parentId);
        return ResponseEntity.ok(ApiResponse.success("Child categories retrieved successfully", categories));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a category")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Category deleted successfully", null));
    }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Activate a category")
    public ResponseEntity<ApiResponse<CategoryDTO>> activate(
        @PathVariable Long id,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        CategoryDTO category = categoryService.activate(id, user.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Category activated successfully", category));
    }

    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate a category")
    public ResponseEntity<ApiResponse<CategoryDTO>> deactivate(
        @PathVariable Long id,
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        CategoryDTO category = categoryService.deactivate(id, user.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Category deactivated successfully", category));
    }
}
