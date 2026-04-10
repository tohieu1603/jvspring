package com.example.review_service.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import com.example.review_service.domain.entity.ReviewJpaEntity;

/**
 * Integration tests for {@link ReviewRepository} using an in-memory H2 database.
 *
 * <p>{@code @DataJpaTest} auto-configures the JPA slice: only the repository,
 * entity, and H2 datasource are loaded — no web or service layer.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ReviewRepository")
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static final String PRODUCT_A  = "product-A";
    private static final String PRODUCT_B  = "product-B";
    private static final Long   USER_1     = 1L;
    private static final Long   USER_2     = 2L;
    private static final Long   USER_3     = 3L;

    private ReviewJpaEntity buildAndSave(String productId, Long userId, int rating, String status) {
        ReviewJpaEntity entity = ReviewJpaEntity.builder()
                .productId(productId)
                .userId(userId)
                .rating(rating)
                .title("Title for " + productId)
                .comment("Comment by user " + userId)
                .status(status)
                .build();
        return reviewRepository.saveAndFlush(entity);
    }

    @BeforeEach
    void clearDb() {
        reviewRepository.deleteAll();
    }

    // =========================================================================
    // findByProductIdAndStatus
    // =========================================================================

    @Nested
    @DisplayName("findByProductIdAndStatus")
    class FindByProductIdAndStatus {

        @Test
        @DisplayName("returns only APPROVED reviews for a product, excludes PENDING")
        void returnsOnlyApprovedExcludesPending() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_A, USER_2, 3, "PENDING");
            buildAndSave(PRODUCT_A, USER_3, 4, "APPROVED");

            Pageable pageable = PageRequest.of(0, 20);

            // when
            Page<ReviewJpaEntity> result =
                    reviewRepository.findByProductIdAndStatus(PRODUCT_A, "APPROVED", pageable);

            // then
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getContent()).allMatch(r -> r.getStatus().equals("APPROVED"));
            assertThat(result.getContent()).allMatch(r -> r.getProductId().equals(PRODUCT_A));
        }

        @Test
        @DisplayName("returns empty page when no reviews match status")
        void returnsEmptyWhenNoMatch() {
            // given — only PENDING reviews exist
            buildAndSave(PRODUCT_A, USER_1, 3, "PENDING");

            Pageable pageable = PageRequest.of(0, 20);

            // when
            Page<ReviewJpaEntity> result =
                    reviewRepository.findByProductIdAndStatus(PRODUCT_A, "APPROVED", pageable);

            // then
            assertThat(result.getContent()).isEmpty();
            assertThat(result.getTotalElements()).isZero();
        }

        @Test
        @DisplayName("does not return reviews belonging to a different product")
        void doesNotReturnOtherProducts() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_B, USER_1, 4, "APPROVED");

            Pageable pageable = PageRequest.of(0, 20);

            // when
            Page<ReviewJpaEntity> result =
                    reviewRepository.findByProductIdAndStatus(PRODUCT_A, "APPROVED", pageable);

            // then
            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getProductId()).isEqualTo(PRODUCT_A);
        }
    }

    // =========================================================================
    // existsByProductIdAndUserId
    // =========================================================================

    @Nested
    @DisplayName("existsByProductIdAndUserId")
    class ExistsByProductIdAndUserId {

        @Test
        @DisplayName("returns true when review exists for product + user combination")
        void returnsTrueWhenExists() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 4, "PENDING");

            // when / then
            assertThat(reviewRepository.existsByProductIdAndUserId(PRODUCT_A, USER_1)).isTrue();
        }

        @Test
        @DisplayName("returns false when no review exists for product + user combination")
        void returnsFalseWhenNotExists() {
            // given — USER_2 has not reviewed PRODUCT_A
            buildAndSave(PRODUCT_A, USER_1, 4, "PENDING");

            // when / then
            assertThat(reviewRepository.existsByProductIdAndUserId(PRODUCT_A, USER_2)).isFalse();
        }

        @Test
        @DisplayName("returns false when user has reviewed a different product")
        void returnsFalseForDifferentProduct() {
            // given
            buildAndSave(PRODUCT_B, USER_1, 5, "APPROVED");

            // when / then
            assertThat(reviewRepository.existsByProductIdAndUserId(PRODUCT_A, USER_1)).isFalse();
        }
    }

    // =========================================================================
    // findByUserId (paginated)
    // =========================================================================

    @Nested
    @DisplayName("findByUserId")
    class FindByUserId {

        @Test
        @DisplayName("returns paginated reviews for a specific user across all statuses")
        void returnsPaginatedResultsForUser() {
            // given — USER_1 has 3 reviews; USER_2 has 1
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_B, USER_1, 3, "PENDING");
            buildAndSave("product-C", USER_1, 4, "REJECTED");
            buildAndSave(PRODUCT_A, USER_2, 2, "APPROVED");

            Pageable pageable = PageRequest.of(0, 20);

            // when
            Page<ReviewJpaEntity> result = reviewRepository.findByUserId(USER_1, pageable);

            // then
            assertThat(result.getTotalElements()).isEqualTo(3);
            assertThat(result.getContent()).allMatch(r -> r.getUserId().equals(USER_1));
        }

        @Test
        @DisplayName("respects page size — returns only requested number per page")
        void respectsPageSize() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_B, USER_1, 3, "PENDING");
            buildAndSave("product-C", USER_1, 4, "APPROVED");

            Pageable pageOf2 = PageRequest.of(0, 2);

            // when
            Page<ReviewJpaEntity> result = reviewRepository.findByUserId(USER_1, pageOf2);

            // then
            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(3);
            assertThat(result.getTotalPages()).isEqualTo(2);
        }

        @Test
        @DisplayName("returns empty page when user has no reviews")
        void returnsEmptyForUserWithNoReviews() {
            // given — only USER_1 has a review
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");

            Pageable pageable = PageRequest.of(0, 20);

            // when
            Page<ReviewJpaEntity> result = reviewRepository.findByUserId(USER_2, pageable);

            // then
            assertThat(result.getContent()).isEmpty();
        }
    }

    // =========================================================================
    // findRatingDistributionByProductId
    // =========================================================================

    @Nested
    @DisplayName("findRatingDistributionByProductId")
    class FindRatingDistributionByProductId {

        @Test
        @DisplayName("returns correct count per star rating for APPROVED reviews")
        void returnsCorrectCountPerRating() {
            // given — 2 five-star, 1 four-star; plus a PENDING 5-star that should be excluded
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_A, USER_2, 5, "APPROVED");
            buildAndSave(PRODUCT_A, USER_3, 4, "APPROVED");
            buildAndSave(PRODUCT_A, 4L,     5, "PENDING");  // excluded by query

            // when
            List<Object[]> rows = reviewRepository.findRatingDistributionByProductId(PRODUCT_A);

            // then — query groups by rating; convert to map for easy assertion
            java.util.Map<Integer, Long> dist = new java.util.HashMap<>();
            for (Object[] row : rows) {
                dist.put((Integer) row[0], (Long) row[1]);
            }

            assertThat(dist).containsEntry(5, 2L);
            assertThat(dist).containsEntry(4, 1L);
            assertThat(dist).doesNotContainKey(3); // no 3-star approved reviews
        }

        @Test
        @DisplayName("returns empty list when product has no APPROVED reviews")
        void returnsEmptyWhenNoApprovedReviews() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 5, "PENDING");

            // when
            List<Object[]> rows = reviewRepository.findRatingDistributionByProductId(PRODUCT_A);

            // then
            assertThat(rows).isEmpty();
        }

        @Test
        @DisplayName("does not include reviews from other products")
        void excludesOtherProducts() {
            // given
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_B, USER_2, 1, "APPROVED"); // different product

            // when
            List<Object[]> rows = reviewRepository.findRatingDistributionByProductId(PRODUCT_A);

            // then — only PRODUCT_A rows returned
            assertThat(rows).hasSize(1);
            assertThat(rows.get(0)[0]).isEqualTo(5);
            assertThat(rows.get(0)[1]).isEqualTo(1L);
        }
    }

    // =========================================================================
    // Unique constraint: (productId, userId)
    // =========================================================================

    @Nested
    @DisplayName("Unique constraint (productId, userId)")
    class UniqueConstraint {

        @Test
        @DisplayName("throws DataIntegrityViolationException when saving duplicate productId+userId")
        void throwsOnDuplicateProductUser() {
            // given — first save succeeds
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");

            // when / then — second save with same productId+userId must fail
            assertThatThrownBy(() -> buildAndSave(PRODUCT_A, USER_1, 3, "PENDING"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        @DisplayName("allows same user to review different products")
        void allowsSameUserDifferentProducts() {
            // given / when — these should both succeed without exception
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_B, USER_1, 3, "PENDING");

            // then
            assertThat(reviewRepository.count()).isEqualTo(2);
        }

        @Test
        @DisplayName("allows different users to review the same product")
        void allowsDifferentUsersSameProduct() {
            // given / when
            buildAndSave(PRODUCT_A, USER_1, 5, "APPROVED");
            buildAndSave(PRODUCT_A, USER_2, 4, "APPROVED");

            // then
            assertThat(reviewRepository.count()).isEqualTo(2);
        }
    }
}
