package com.example.review_service.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.example.review_service.application.dto.CreateReviewRequest;
import com.example.review_service.application.dto.RatingSummaryDTO;
import com.example.review_service.application.dto.ReviewDTO;
import com.example.review_service.application.dto.UpdateReviewRequest;
import com.example.review_service.domain.entity.ReviewJpaEntity;
import org.springframework.dao.DataIntegrityViolationException;

import com.example.review_service.domain.repository.ReviewRepository;
import com.example.review_service.exception.DuplicateReviewException;
import com.example.review_service.exception.ReviewAccessDeniedException;
import com.example.review_service.exception.ReviewNotFoundException;
import com.example.review_service.infrastructure.client.OrderServiceClient;
import com.example.review_service.infrastructure.client.ProductServiceClient;
import com.microservices.common.dto.PageResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReviewApplicationService")
class ReviewApplicationServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private OrderServiceClient orderServiceClient;

    @Mock
    private ProductServiceClient productServiceClient;

    @InjectMocks
    private ReviewApplicationService reviewService;

    // -------------------------------------------------------------------------
    // Shared fixtures
    // -------------------------------------------------------------------------

    private static final Long   REVIEW_ID  = 1L;
    private static final Long   USER_ID    = 42L;
    private static final Long   OTHER_USER = 99L;
    private static final String PRODUCT_ID = "product-123";

    private ReviewJpaEntity buildEntity(Long id, Long userId, int rating, String status) {
        Instant now = Instant.now();
        return ReviewJpaEntity.builder()
                .id(id)
                .productId(PRODUCT_ID)
                .userId(userId)
                .rating(rating)
                .title("Great product")
                .comment("Really liked it")
                .status(status)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    // =========================================================================
    // createReview
    // =========================================================================

    @Nested
    @DisplayName("createReview")
    class CreateReview {

        @Test
        @DisplayName("saves entity and returns DTO with correct fields")
        void success() {
            // given
            CreateReviewRequest request = CreateReviewRequest.builder()
                    .productId(PRODUCT_ID)
                    .rating(4)
                    .title("Great product")
                    .comment("Really liked it")
                    .build();

            ReviewJpaEntity saved = buildEntity(REVIEW_ID, USER_ID, 4, "PENDING");

            // Stub: product exists, purchase verified
            when(productServiceClient.isProductActiveAndExists(PRODUCT_ID)).thenReturn(true);
            when(orderServiceClient.hasUserPurchasedProduct(USER_ID, PRODUCT_ID)).thenReturn(true);
            when(reviewRepository.save(any(ReviewJpaEntity.class))).thenReturn(saved);

            // when
            ReviewDTO result = reviewService.createReview(USER_ID, request);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(REVIEW_ID);
            assertThat(result.getProductId()).isEqualTo(PRODUCT_ID);
            assertThat(result.getUserId()).isEqualTo(USER_ID);
            assertThat(result.getRating()).isEqualTo(4);
            assertThat(result.getTitle()).isEqualTo("Great product");
            assertThat(result.getComment()).isEqualTo("Really liked it");
            assertThat(result.getStatus()).isEqualTo("PENDING");
            assertThat(result.getCreatedAt()).isNotNull();

            ArgumentCaptor<ReviewJpaEntity> captor = ArgumentCaptor.forClass(ReviewJpaEntity.class);
            verify(reviewRepository).save(captor.capture());
            assertThat(captor.getValue().getStatus()).isEqualTo("PENDING");
            assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("throws DuplicateReviewException on DB unique constraint violation (race-condition safe)")
        void throwsDuplicateOnConstraintViolation() {
            // given — product/purchase pass, but DB rejects the insert
            CreateReviewRequest request = CreateReviewRequest.builder()
                    .productId(PRODUCT_ID)
                    .rating(3)
                    .comment("Good enough product")
                    .build();

            when(productServiceClient.isProductActiveAndExists(PRODUCT_ID)).thenReturn(true);
            when(orderServiceClient.hasUserPurchasedProduct(USER_ID, PRODUCT_ID)).thenReturn(true);
            when(reviewRepository.save(any(ReviewJpaEntity.class)))
                    .thenThrow(new DataIntegrityViolationException("uk_review_product_user"));

            // when / then
            assertThatThrownBy(() -> reviewService.createReview(USER_ID, request))
                    .isInstanceOf(DuplicateReviewException.class)
                    .hasMessageContaining("already reviewed");
        }

        @Test
        @DisplayName("throws IllegalArgumentException when product does not exist")
        void throwsWhenProductNotFound() {
            // given
            CreateReviewRequest request = CreateReviewRequest.builder()
                    .productId(PRODUCT_ID)
                    .rating(3)
                    .comment("Good enough product")
                    .build();

            when(productServiceClient.isProductActiveAndExists(PRODUCT_ID)).thenReturn(false);

            // when / then
            assertThatThrownBy(() -> reviewService.createReview(USER_ID, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Product not found");

            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException when user has not purchased the product")
        void throwsWhenNotPurchased() {
            // given
            CreateReviewRequest request = CreateReviewRequest.builder()
                    .productId(PRODUCT_ID)
                    .rating(3)
                    .comment("Good enough product")
                    .build();

            when(productServiceClient.isProductActiveAndExists(PRODUCT_ID)).thenReturn(true);
            when(orderServiceClient.hasUserPurchasedProduct(USER_ID, PRODUCT_ID)).thenReturn(false);

            // when / then
            assertThatThrownBy(() -> reviewService.createReview(USER_ID, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("haven't purchased");

            verify(reviewRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws IllegalArgumentException when comment contains profanity")
        void throwsOnProfanity() {
            // given — "badword1" is in the profanity list
            CreateReviewRequest request = CreateReviewRequest.builder()
                    .productId(PRODUCT_ID)
                    .rating(3)
                    .title("Normal title")
                    .comment("This product is badword1 terrible")
                    .build();

            // when / then — profanity check fires before any service calls
            assertThatThrownBy(() -> reviewService.createReview(USER_ID, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("inappropriate content");

            verify(reviewRepository, never()).save(any());
        }
    }

    // =========================================================================
    // getReview
    // =========================================================================

    @Nested
    @DisplayName("getReview")
    class GetReview {

        @Test
        @DisplayName("returns DTO when review exists")
        void success() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, USER_ID, 5, "APPROVED");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));

            // when
            ReviewDTO result = reviewService.getReview(REVIEW_ID);

            // then
            assertThat(result.getId()).isEqualTo(REVIEW_ID);
            assertThat(result.getStatus()).isEqualTo("APPROVED");
        }

        @Test
        @DisplayName("throws ReviewNotFoundException when review does not exist")
        void throwsNotFound() {
            // given
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> reviewService.getReview(REVIEW_ID))
                    .isInstanceOf(ReviewNotFoundException.class)
                    .hasMessageContaining(String.valueOf(REVIEW_ID));
        }
    }

    // =========================================================================
    // getProductReviews
    // =========================================================================

    @Nested
    @DisplayName("getProductReviews")
    class GetProductReviews {

        @Test
        @DisplayName("delegates to findByProductIdAndStatus(APPROVED) and returns correct PageResponse")
        void delegatesToApprovedQuery() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, USER_ID, 4, "APPROVED");
            Page<ReviewJpaEntity> page = new PageImpl<>(List.of(entity));

            when(reviewRepository.findByProductIdAndStatus(eq(PRODUCT_ID), eq("APPROVED"), any(Pageable.class)))
                    .thenReturn(page);

            // when
            PageResponse<ReviewDTO> result = reviewService.getProductReviews(PRODUCT_ID, 0, 20);

            // then
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getStatus()).isEqualTo("APPROVED");
            assertThat(result.getTotalElements()).isEqualTo(1);
            assertThat(result.isFirst()).isTrue();

            verify(reviewRepository).findByProductIdAndStatus(eq(PRODUCT_ID), eq("APPROVED"), any(Pageable.class));
            verify(reviewRepository, never()).findByProductId(any(), any());
        }
    }

    // =========================================================================
    // getMyReviews
    // =========================================================================

    @Nested
    @DisplayName("getMyReviews")
    class GetMyReviews {

        @Test
        @DisplayName("delegates to findByUserId and returns PageResponse")
        void delegatesToFindByUserId() {
            // given
            ReviewJpaEntity pending = buildEntity(REVIEW_ID, USER_ID, 3, "PENDING");
            ReviewJpaEntity approved = buildEntity(2L, USER_ID, 5, "APPROVED");
            Page<ReviewJpaEntity> page = new PageImpl<>(List.of(pending, approved));

            when(reviewRepository.findByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(page);

            // when
            PageResponse<ReviewDTO> result = reviewService.getMyReviews(USER_ID, 0, 20);

            // then
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(2);

            verify(reviewRepository).findByUserId(eq(USER_ID), any(Pageable.class));
        }
    }

    // =========================================================================
    // updateReview
    // =========================================================================

    @Nested
    @DisplayName("updateReview")
    class UpdateReview {

        @Test
        @DisplayName("updates fields, resets status to PENDING, returns DTO")
        void success() {
            // given
            ReviewJpaEntity existing = buildEntity(REVIEW_ID, USER_ID, 3, "APPROVED");
            UpdateReviewRequest request = UpdateReviewRequest.builder()
                    .rating(5)
                    .title("Updated title")
                    .comment("Updated comment")
                    .build();

            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(existing));
            when(reviewRepository.save(any(ReviewJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // when
            ReviewDTO result = reviewService.updateReview(REVIEW_ID, USER_ID, request);

            // then
            assertThat(result.getRating()).isEqualTo(5);
            assertThat(result.getTitle()).isEqualTo("Updated title");
            assertThat(result.getComment()).isEqualTo("Updated comment");
            assertThat(result.getStatus()).isEqualTo("PENDING");
        }

        @Test
        @DisplayName("throws ReviewNotFoundException when review does not exist")
        void throwsNotFound() {
            // given
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> reviewService.updateReview(REVIEW_ID, USER_ID, new UpdateReviewRequest()))
                    .isInstanceOf(ReviewNotFoundException.class);
        }

        @Test
        @DisplayName("throws ReviewAccessDeniedException when userId does not match")
        void throwsAccessDenied() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, OTHER_USER, 4, "PENDING");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));

            // when / then
            assertThatThrownBy(() -> reviewService.updateReview(REVIEW_ID, USER_ID, new UpdateReviewRequest()))
                    .isInstanceOf(ReviewAccessDeniedException.class)
                    .hasMessageContaining(String.valueOf(USER_ID));
        }

        @Test
        @DisplayName("only updates fields provided in request; null fields are left unchanged")
        void partialUpdate() {
            // given
            ReviewJpaEntity existing = buildEntity(REVIEW_ID, USER_ID, 3, "APPROVED");
            UpdateReviewRequest request = UpdateReviewRequest.builder()
                    .rating(null)  // no rating change
                    .title(null)   // no title change
                    .comment("New comment only")
                    .build();

            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(existing));
            when(reviewRepository.save(any(ReviewJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // when
            ReviewDTO result = reviewService.updateReview(REVIEW_ID, USER_ID, request);

            // then
            assertThat(result.getRating()).isEqualTo(3);        // unchanged
            assertThat(result.getTitle()).isEqualTo("Great product"); // unchanged
            assertThat(result.getComment()).isEqualTo("New comment only");
            assertThat(result.getStatus()).isEqualTo("PENDING"); // always reset
        }
    }

    // =========================================================================
    // deleteReview
    // =========================================================================

    @Nested
    @DisplayName("deleteReview")
    class DeleteReview {

        @Test
        @DisplayName("calls repository.delete when owner requests deletion")
        void success() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, USER_ID, 4, "APPROVED");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));

            // when
            reviewService.deleteReview(REVIEW_ID, USER_ID);

            // then
            verify(reviewRepository).delete(entity);
        }

        @Test
        @DisplayName("throws ReviewNotFoundException when review does not exist")
        void throwsNotFound() {
            // given
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> reviewService.deleteReview(REVIEW_ID, USER_ID))
                    .isInstanceOf(ReviewNotFoundException.class);

            verify(reviewRepository, never()).delete(any());
        }

        @Test
        @DisplayName("throws ReviewAccessDeniedException when userId does not match owner")
        void throwsAccessDenied() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, OTHER_USER, 4, "APPROVED");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));

            // when / then
            assertThatThrownBy(() -> reviewService.deleteReview(REVIEW_ID, USER_ID))
                    .isInstanceOf(ReviewAccessDeniedException.class);

            verify(reviewRepository, never()).delete(any());
        }
    }

    // =========================================================================
    // getProductRatingSummary
    // =========================================================================

    @Nested
    @DisplayName("getProductRatingSummary")
    class GetProductRatingSummary {

        @Test
        @DisplayName("returns correct averageRating, totalReviews, and ratingDistribution")
        void correctSummaryFromDistribution() {
            // given — 2 five-star, 1 four-star, 1 three-star
            List<Object[]> distribution = List.of(
                    new Object[]{5, 2L},
                    new Object[]{4, 1L},
                    new Object[]{3, 1L}
            );
            when(reviewRepository.findRatingDistributionByProductId(PRODUCT_ID)).thenReturn(distribution);

            // when
            RatingSummaryDTO result = reviewService.getProductRatingSummary(PRODUCT_ID);

            // then
            // totalReviews = 4, sum = 5*2 + 4*1 + 3*1 = 17, avg = 17/4 = 4.25
            assertThat(result.getProductId()).isEqualTo(PRODUCT_ID);
            assertThat(result.getTotalReviews()).isEqualTo(4L);
            assertThat(result.getAverageRating()).isEqualTo(4.25);
            assertThat(result.getRatingDistribution()).containsEntry(5, 2L);
            assertThat(result.getRatingDistribution()).containsEntry(4, 1L);
            assertThat(result.getRatingDistribution()).containsEntry(3, 1L);
            // unrepresented stars default to 0
            assertThat(result.getRatingDistribution()).containsEntry(2, 0L);
            assertThat(result.getRatingDistribution()).containsEntry(1, 0L);
        }

        @Test
        @DisplayName("returns averageRating=0 and all stars at 0 when no reviews exist")
        void emptyDistributionWhenNoReviews() {
            // given
            when(reviewRepository.findRatingDistributionByProductId(PRODUCT_ID))
                    .thenReturn(Collections.emptyList());

            // when
            RatingSummaryDTO result = reviewService.getProductRatingSummary(PRODUCT_ID);

            // then
            assertThat(result.getTotalReviews()).isZero();
            assertThat(result.getAverageRating()).isZero();
            assertThat(result.getRatingDistribution()).hasSize(5);
            for (int i = 1; i <= 5; i++) {
                assertThat(result.getRatingDistribution()).containsEntry(i, 0L);
            }
        }
    }

    // =========================================================================
    // approveReview / rejectReview
    // =========================================================================

    @Nested
    @DisplayName("approveReview")
    class ApproveReview {

        @Test
        @DisplayName("sets status to APPROVED and returns DTO when caller is admin")
        void setsApprovedStatus() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, USER_ID, 4, "PENDING");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));
            when(reviewRepository.save(any(ReviewJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // when
            ReviewDTO result = reviewService.approveReview(REVIEW_ID, true);

            // then
            assertThat(result.getStatus()).isEqualTo("APPROVED");
            verify(reviewRepository).save(entity);
        }

        @Test
        @DisplayName("throws ReviewAccessDeniedException when caller is not admin")
        void throwsWhenNotAdmin() {
            assertThatThrownBy(() -> reviewService.approveReview(REVIEW_ID, false))
                    .isInstanceOf(ReviewAccessDeniedException.class);

            verify(reviewRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws ReviewNotFoundException when review does not exist")
        void throwsNotFound() {
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reviewService.approveReview(REVIEW_ID, true))
                    .isInstanceOf(ReviewNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("rejectReview")
    class RejectReview {

        @Test
        @DisplayName("sets status to REJECTED and returns DTO when caller is admin")
        void setsRejectedStatus() {
            // given
            ReviewJpaEntity entity = buildEntity(REVIEW_ID, USER_ID, 4, "PENDING");
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.of(entity));
            when(reviewRepository.save(any(ReviewJpaEntity.class))).thenAnswer(inv -> inv.getArgument(0));

            // when
            ReviewDTO result = reviewService.rejectReview(REVIEW_ID, true);

            // then
            assertThat(result.getStatus()).isEqualTo("REJECTED");
            verify(reviewRepository).save(entity);
        }

        @Test
        @DisplayName("throws ReviewAccessDeniedException when caller is not admin")
        void throwsWhenNotAdmin() {
            assertThatThrownBy(() -> reviewService.rejectReview(REVIEW_ID, false))
                    .isInstanceOf(ReviewAccessDeniedException.class);

            verify(reviewRepository, never()).findById(any());
        }

        @Test
        @DisplayName("throws ReviewNotFoundException when review does not exist")
        void throwsNotFound() {
            when(reviewRepository.findById(REVIEW_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> reviewService.rejectReview(REVIEW_ID, true))
                    .isInstanceOf(ReviewNotFoundException.class);
        }
    }
}
