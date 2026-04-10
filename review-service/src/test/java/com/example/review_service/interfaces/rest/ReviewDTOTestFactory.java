package com.example.review_service.interfaces.rest;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;

import com.example.review_service.application.dto.ReviewDTO;
import com.microservices.common.dto.PageResponse;

/**
 * Plain-Java factory for constructing {@link ReviewDTO} and
 * {@link PageResponse} instances in controller slice tests.
 *
 * <p>Deliberately avoids all Lombok-generated code (builders, setters, all-args
 * constructors) so that IDE tooling with a broken Lombok LSP processor can still
 * resolve every symbol in this file. Raw reflection is used to instantiate and
 * populate the Lombok-annotated DTOs.
 */
final class ReviewDTOTestFactory {

    private ReviewDTOTestFactory() {}

    /**
     * Creates a {@link ReviewDTO} with all fields set via reflection.
     * The parameter order mirrors the field declaration order in {@code ReviewDTO}.
     */
    static ReviewDTO reviewDTO(Long id, Long userId, String productId,
                               int rating, String title, String status) {
        try {
            Constructor<ReviewDTO> ctor = ReviewDTO.class.getDeclaredConstructor();
            ctor.setAccessible(true);
            ReviewDTO dto = ctor.newInstance();
            setField(dto, "id", id);
            setField(dto, "productId", productId);
            setField(dto, "userId", userId);
            setField(dto, "rating", rating);
            setField(dto, "title", title);
            setField(dto, "comment", "comment");
            setField(dto, "status", status);
            setField(dto, "createdAt", Instant.now());
            setField(dto, "updatedAt", Instant.now());
            return dto;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build ReviewDTO fixture", e);
        }
    }

    /**
     * Wraps a single {@link ReviewDTO} in a {@link PageResponse} with sensible
     * paging defaults. Fields are set via reflection to avoid Lombok setter calls.
     */
    static PageResponse<ReviewDTO> singlePage(ReviewDTO dto) {
        try {
            Constructor<PageResponse> ctor = PageResponse.class.getDeclaredConstructor();
            ctor.setAccessible(true);
            @SuppressWarnings("unchecked")
            PageResponse<ReviewDTO> page = (PageResponse<ReviewDTO>) ctor.newInstance();
            setField(page, "content", List.of(dto));
            setField(page, "pageNumber", 0);
            setField(page, "pageSize", 20);
            setField(page, "totalElements", 1L);
            setField(page, "totalPages", 1);
            setField(page, "first", true);
            setField(page, "last", false);
            return page;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build PageResponse fixture", e);
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
