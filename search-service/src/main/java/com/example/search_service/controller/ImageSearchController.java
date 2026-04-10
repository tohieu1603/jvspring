package com.example.search_service.controller;

import java.util.Base64;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.search_service.service.AiSearchService;
import com.example.search_service.service.AiSearchService.ImageIntentResponse;
import com.example.search_service.entity.ProductDocument;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * AI Image Search — upload ảnh sản phẩm, AI phân tích và tìm sản phẩm tương tự.
 */
@RestController
@RequestMapping("/api/search/ai/image")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "AI Image Search", description = "Tìm kiếm sản phẩm bằng hình ảnh")
public class ImageSearchController {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private final AiSearchService aiSearchService;

    /**
     * POST /api/search/ai/image/search
     * Upload ảnh → AI phân tích → tìm sản phẩm tương tự trong Elasticsearch.
     */
    @PostMapping(value = "/search", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Tìm kiếm bằng ảnh",
            description = "Upload ảnh sản phẩm, AI sẽ nhận diện và tìm sản phẩm tương tự. "
                    + "Hỗ trợ JPEG, PNG, WebP. Tối đa 10MB."
    )
    public ResponseEntity<ApiResponse<PageResponse<ProductDocument>>> searchByImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(value = "size", defaultValue = "20") @Min(1) @Max(100) int size) {

        // Validate file
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("File ảnh không được để trống"));
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("File ảnh quá lớn, tối đa 10MB"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Chỉ hỗ trợ file ảnh (JPEG, PNG, WebP)"));
        }

        try {
            String base64 = Base64.getEncoder().encodeToString(file.getBytes());
            log.info("Image search: filename={}, size={}KB, type={}",
                    file.getOriginalFilename(), file.getSize() / 1024, contentType);

            PageResponse<ProductDocument> result = aiSearchService.imageSearch(base64, contentType, page, size);
            return ResponseEntity.ok(ApiResponse.success(result));

        } catch (Exception e) {
            log.error("Image search failed: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Lỗi xử lý ảnh: " + e.getMessage()));
        }
    }

    /**
     * POST /api/search/ai/image/analyze
     * Upload ảnh → AI phân tích → trả về mô tả sản phẩm (không tìm kiếm).
     * Frontend dùng để hiển thị "Đang tìm: Giày Nike đen..." trước khi load kết quả.
     */
    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Phân tích ảnh sản phẩm",
            description = "Upload ảnh, AI trả về mô tả sản phẩm (tên, thương hiệu, màu sắc). "
                    + "Dùng để preview trước khi tìm kiếm."
    )
    public ResponseEntity<ApiResponse<ImageIntentResponse>> analyzeImage(
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("File ảnh không được để trống"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Chỉ hỗ trợ file ảnh"));
        }

        try {
            String base64 = Base64.getEncoder().encodeToString(file.getBytes());
            ImageIntentResponse result = aiSearchService.analyzeImage(base64, contentType);

            if (result == null) {
                return ResponseEntity.ok(ApiResponse.error("Không nhận diện được sản phẩm trong ảnh"));
            }
            return ResponseEntity.ok(ApiResponse.success(result));

        } catch (Exception e) {
            log.error("Image analyze failed: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Lỗi phân tích ảnh"));
        }
    }
}
