package com.example.review_service.interfaces.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.review_service.application.dto.ReviewDTO;
import com.example.review_service.application.service.ReviewApplicationService;
import com.example.review_service.config.JwtConfig;
import com.example.review_service.config.ReviewJwtAuthenticationFilter;
import com.example.review_service.config.SecurityConfig;
import com.example.review_service.exception.ReviewNotFoundException;
import com.microservices.common.dto.PageResponse;

/**
 * Slice test for {@link ReviewController}.
 *
 * <p>Security is exercised via the real {@link SecurityConfig} + JWT filter chain.
 * Authenticated endpoints use {@link WithMockAuthenticatedUser} to inject an
 * {@link com.microservices.common.security.AuthenticatedUser} directly into the
 * Spring Security context, bypassing JWT parsing entirely.
 *
 * <p>All fixture DTOs are built by {@link ReviewDTOTestFactory}, which uses raw
 * reflection so the IDE's broken Lombok LSP processor does not cause false errors.
 */
@WebMvcTest(ReviewController.class)
@Import({SecurityConfig.class, ReviewJwtAuthenticationFilter.class, JwtConfig.class})
@ActiveProfiles("test")
@DisplayName("ReviewController")
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewApplicationService reviewService;

    private static final Long   REVIEW_ID  = 1L;
    private static final Long   USER_ID    = 42L;
    private static final String PRODUCT_ID = "product-123";

    // Convenience aliases — delegates to ReviewDTOTestFactory (no Lombok in that class)
    private ReviewDTO dto(String status) {
        return ReviewDTOTestFactory.reviewDTO(REVIEW_ID, USER_ID, PRODUCT_ID, 4, "Great product", status);
    }

    private ReviewDTO dto(int rating, String title, String status) {
        return ReviewDTOTestFactory.reviewDTO(REVIEW_ID, USER_ID, PRODUCT_ID, rating, title, status);
    }

    private PageResponse<ReviewDTO> page(ReviewDTO d) {
        return ReviewDTOTestFactory.singlePage(d);
    }

    // =========================================================================
    // POST /api/reviews
    // =========================================================================

    @Nested
    @DisplayName("POST /api/reviews")
    class PostApiReviews {

        @Test
        @DisplayName("returns 201 Created with valid body when authenticated")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns201WithValidBody() throws Exception {
            when(reviewService.createReview(eq(USER_ID), any())).thenReturn(dto("PENDING"));

            String body = """
                    {
                      "productId": "product-123",
                      "rating": 4,
                      "title": "Great product",
                      "comment": "Really liked it"
                    }
                    """;

            mockMvc.perform(post("/api/reviews")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(REVIEW_ID))
                    .andExpect(jsonPath("$.data.productId").value(PRODUCT_ID))
                    .andExpect(jsonPath("$.data.rating").value(4));
        }

        @Test
        @DisplayName("returns 400 Bad Request when rating is missing")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns400WhenRatingMissing() throws Exception {
            String body = """
                    {
                      "productId": "product-123",
                      "title": "No rating here"
                    }
                    """;

            mockMvc.perform(post("/api/reviews")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 Bad Request when productId is blank")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns400WhenProductIdBlank() throws Exception {
            String body = """
                    {
                      "productId": "",
                      "rating": 3
                    }
                    """;

            mockMvc.perform(post("/api/reviews")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            String body = """
                    {
                      "productId": "product-123",
                      "rating": 4
                    }
                    """;

            mockMvc.perform(post("/api/reviews")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }
    }

    // =========================================================================
    // GET /api/reviews/{id}
    // =========================================================================

    @Nested
    @DisplayName("GET /api/reviews/{id}")
    class GetApiReviewsById {

        @Test
        @DisplayName("returns 200 OK — no auth required")
        void returns200() throws Exception {
            when(reviewService.getReview(REVIEW_ID)).thenReturn(dto("APPROVED"));

            mockMvc.perform(get("/api/reviews/{id}", REVIEW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(REVIEW_ID))
                    .andExpect(jsonPath("$.data.productId").value(PRODUCT_ID));
        }

        @Test
        @DisplayName("returns 404 Not Found when review does not exist")
        void returns404WhenNotFound() throws Exception {
            when(reviewService.getReview(REVIEW_ID))
                    .thenThrow(new ReviewNotFoundException("Review not found: " + REVIEW_ID));

            mockMvc.perform(get("/api/reviews/{id}", REVIEW_ID))
                    .andExpect(status().isNotFound());
        }
    }

    // =========================================================================
    // GET /api/reviews/product/{productId}
    // =========================================================================

    @Nested
    @DisplayName("GET /api/reviews/product/{productId}")
    class GetApiReviewsByProduct {

        @Test
        @DisplayName("returns 200 OK — no authentication required")
        void returns200WithoutAuth() throws Exception {
            when(reviewService.getProductReviews(eq(PRODUCT_ID), anyInt(), anyInt()))
                    .thenReturn(page(dto("APPROVED")));

            mockMvc.perform(get("/api/reviews/product/{productId}", PRODUCT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.content[0].productId").value(PRODUCT_ID));
        }
    }

    // =========================================================================
    // GET /api/reviews/my
    // =========================================================================

    @Nested
    @DisplayName("GET /api/reviews/my")
    class GetApiReviewsMy {

        @Test
        @DisplayName("returns 200 OK when authenticated")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns200WhenAuthenticated() throws Exception {
            when(reviewService.getMyReviews(eq(USER_ID), anyInt(), anyInt()))
                    .thenReturn(page(dto("PENDING")));

            mockMvc.perform(get("/api/reviews/my"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content[0].userId").value(USER_ID));
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(get("/api/reviews/my"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // =========================================================================
    // PUT /api/reviews/{id}
    // =========================================================================

    @Nested
    @DisplayName("PUT /api/reviews/{id}")
    class PutApiReviewsById {

        @Test
        @DisplayName("returns 200 OK when authenticated")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns200WhenAuthenticated() throws Exception {
            when(reviewService.updateReview(eq(REVIEW_ID), eq(USER_ID), any()))
                    .thenReturn(dto(5, "Even better", "PENDING"));

            String body = """
                    {
                      "rating": 5,
                      "title": "Even better",
                      "comment": "Updated"
                    }
                    """;

            mockMvc.perform(put("/api/reviews/{id}", REVIEW_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.rating").value(5))
                    .andExpect(jsonPath("$.data.title").value("Even better"));
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            String body = """
                    { "rating": 5 }
                    """;

            mockMvc.perform(put("/api/reviews/{id}", REVIEW_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }
    }

    // =========================================================================
    // DELETE /api/reviews/{id}
    // =========================================================================

    @Nested
    @DisplayName("DELETE /api/reviews/{id}")
    class DeleteApiReviewsById {

        @Test
        @DisplayName("returns 204 No Content when authenticated")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns204WhenAuthenticated() throws Exception {
            doNothing().when(reviewService).deleteReview(eq(REVIEW_ID), eq(USER_ID));

            mockMvc.perform(delete("/api/reviews/{id}", REVIEW_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(delete("/api/reviews/{id}", REVIEW_ID))
                    .andExpect(status().isUnauthorized());
        }
    }

    // =========================================================================
    // POST /api/reviews/{id}/approve
    // =========================================================================

    @Nested
    @DisplayName("POST /api/reviews/{id}/approve")
    class PostApiReviewsApprove {

        @Test
        @DisplayName("returns 200 OK with ADMIN role")
        @WithMockAuthenticatedUser(userId = 1, username = "admin", roles = {"ADMIN"})
        void returns200WithAdminRole() throws Exception {
            when(reviewService.approveReview(eq(REVIEW_ID), eq(true))).thenReturn(dto("APPROVED"));

            mockMvc.perform(post("/api/reviews/{id}/approve", REVIEW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("APPROVED"));
        }

        @Test
        @DisplayName("returns 403 Forbidden with USER role")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns403WithUserRole() throws Exception {
            mockMvc.perform(post("/api/reviews/{id}/approve", REVIEW_ID))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(post("/api/reviews/{id}/approve", REVIEW_ID))
                    .andExpect(status().isUnauthorized());
        }
    }

    // =========================================================================
    // POST /api/reviews/{id}/reject
    // =========================================================================

    @Nested
    @DisplayName("POST /api/reviews/{id}/reject")
    class PostApiReviewsReject {

        @Test
        @DisplayName("returns 200 OK with ADMIN role")
        @WithMockAuthenticatedUser(userId = 1, username = "admin", roles = {"ADMIN"})
        void returns200WithAdminRole() throws Exception {
            when(reviewService.rejectReview(eq(REVIEW_ID), eq(true))).thenReturn(dto("REJECTED"));

            mockMvc.perform(post("/api/reviews/{id}/reject", REVIEW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("REJECTED"));
        }

        @Test
        @DisplayName("returns 403 Forbidden with USER role")
        @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
        void returns403WithUserRole() throws Exception {
            mockMvc.perform(post("/api/reviews/{id}/reject", REVIEW_ID))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("returns 401 Unauthorized when not authenticated")
        void returns401WhenNotAuthenticated() throws Exception {
            mockMvc.perform(post("/api/reviews/{id}/reject", REVIEW_ID))
                    .andExpect(status().isUnauthorized());
        }
    }
}
