package com.example.review_service.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.review_service.dto.CreateReviewRequest;
import com.example.review_service.dto.RatingSummaryDTO;
import com.example.review_service.dto.ReviewDTO;
import com.example.review_service.dto.UpdateReviewRequest;
import com.example.review_service.entity.ReviewJpaEntity;
import com.example.review_service.repository.ReviewRepository;
import com.example.review_service.exception.DuplicateReviewException;
import com.example.review_service.exception.ReviewAccessDeniedException;
import com.example.review_service.exception.ReviewNotFoundException;
import com.example.review_service.exception.ServiceUnavailableException;
import com.example.review_service.client.OrderServiceClient;
import com.example.review_service.client.ProductServiceClient;
import com.microservices.common.dto.PageResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewApplicationService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String STATUS_HIDDEN = "HIDDEN";
    /** Marker status used when purchase could not be verified due to order-service outage. */
    private static final String STATUS_UNVERIFIED_PURCHASE = "UNVERIFIED_PURCHASE";

    /**
     * Basic profanity word list — extend as needed.
     * Checks are case-insensitive against individual words in content.
     */
    private static final Set<String> PROFANITY_LIST = Set.of(
            "badword1", "badword2", "offensive", "profanity"
    );

    private final ReviewRepository reviewRepository;
    private final OrderServiceClient orderServiceClient;
    private final ProductServiceClient productServiceClient;

    // -------------------------------------------------------------------------
    // createReview — validates product, purchase, content, then persists
    // -------------------------------------------------------------------------

    @Transactional
    public ReviewDTO createReview(Long userId, CreateReviewRequest request) {
        // Fix #3: content validation (size constraints are on DTO via @Size, but
        // profanity filtering must happen in service layer)
        validateContent(request.getTitle(), request.getComment());

        // Fix #2: verify product exists and is active in catalog-service
        String initialStatus = verifyProductAndGetStatus(request.getProductId());

        // Fix #1: verify purchase; may upgrade status to UNVERIFIED_PURCHASE
        initialStatus = verifyPurchaseAndMaybeUpgradeStatus(userId, request.getProductId(), initialStatus);

        ReviewJpaEntity entity = ReviewJpaEntity.builder()
                .productId(request.getProductId())
                .userId(userId)
                .rating(request.getRating())
                .title(request.getTitle())
                .comment(request.getComment())
                .status(initialStatus)
                .editCount(0)
                .build();

        try {
            return toDTO(reviewRepository.save(entity));
        } catch (DataIntegrityViolationException e) {
            // Fix #4: race-condition safe duplicate detection via DB unique constraint
            throw new DuplicateReviewException("You already reviewed this product");
        }
    }

    // -------------------------------------------------------------------------
    // getReview
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public ReviewDTO getReview(Long id) {
        return toDTO(findById(id));
    }

    // -------------------------------------------------------------------------
    // getProductReviews
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<ReviewDTO> getProductReviews(String productId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ReviewJpaEntity> result = reviewRepository.findByProductIdAndStatus(productId, STATUS_APPROVED, pageable);
        return toPageResponse(result);
    }

    // -------------------------------------------------------------------------
    // getMyReviews
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<ReviewDTO> getMyReviews(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ReviewJpaEntity> result = reviewRepository.findByUserId(userId, pageable);
        return toPageResponse(result);
    }

    // -------------------------------------------------------------------------
    // updateReview — audit previous rating and increment editCount
    // -------------------------------------------------------------------------

    @Transactional
    public ReviewDTO updateReview(Long id, Long userId, UpdateReviewRequest request) {
        ReviewJpaEntity entity = findById(id);
        checkOwnership(entity, userId);

        // Fix #7: store previous rating and increment edit counter before applying changes
        if (request.getRating() != null) {
            entity.setPreviousRating(entity.getRating());   // capture old value
            entity.setRating(request.getRating());
        }
        if (request.getTitle() != null) {
            entity.setTitle(request.getTitle());
        }
        if (request.getComment() != null) {
            entity.setComment(request.getComment());
        }
        entity.setEditCount(entity.getEditCount() + 1);
        entity.setStatus(STATUS_PENDING);

        log.info("Review {} updated by user {}: editCount={}, previousRating={}",
                id, userId, entity.getEditCount(), entity.getPreviousRating());

        return toDTO(reviewRepository.save(entity));
    }

    // -------------------------------------------------------------------------
    // deleteReview
    // -------------------------------------------------------------------------

    @Transactional
    public void deleteReview(Long id, Long userId) {
        ReviewJpaEntity entity = findById(id);
        checkOwnership(entity, userId);
        reviewRepository.delete(entity);
    }

    // -------------------------------------------------------------------------
    // getProductRatingSummary
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public RatingSummaryDTO getProductRatingSummary(String productId) {
        List<Object[]> distribution = reviewRepository.findRatingDistributionByProductId(productId);

        Map<Integer, Long> ratingDistribution = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            ratingDistribution.put(i, 0L);
        }
        long totalReviews = 0L;
        long ratingSum = 0L;
        for (Object[] row : distribution) {
            Integer rating = (Integer) row[0];
            Long count = (Long) row[1];
            ratingDistribution.put(rating, count);
            totalReviews += count;
            ratingSum += (long) rating * count;
        }
        double avgRating = totalReviews > 0 ? (double) ratingSum / totalReviews : 0.0;

        return RatingSummaryDTO.builder()
                .productId(productId)
                .averageRating(avgRating)
                .totalReviews(totalReviews)
                .ratingDistribution(ratingDistribution)
                .build();
    }

    // -------------------------------------------------------------------------
    // approveReview — Fix #6: requires admin flag verified at service layer
    // -------------------------------------------------------------------------

    @Transactional
    public ReviewDTO approveReview(Long id, boolean isAdmin) {
        requireAdmin(isAdmin);
        ReviewJpaEntity entity = findById(id);
        entity.setStatus(STATUS_APPROVED);
        return toDTO(reviewRepository.save(entity));
    }

    // -------------------------------------------------------------------------
    // rejectReview — Fix #6: requires admin flag verified at service layer
    // -------------------------------------------------------------------------

    @Transactional
    public ReviewDTO rejectReview(Long id, boolean isAdmin) {
        requireAdmin(isAdmin);
        ReviewJpaEntity entity = findById(id);
        entity.setStatus(STATUS_REJECTED);
        return toDTO(reviewRepository.save(entity));
    }

    // -------------------------------------------------------------------------
    // deactivateReviewsByProductId — Fix #5: orphaned reviews cleanup
    // -------------------------------------------------------------------------

    /**
     * Hides all non-hidden reviews for a deleted product.
     * Intended to be called when a ProductDeletedEvent is received.
     *
     * @param productId the product that was deleted
     * @return number of reviews that were deactivated
     */
    @Transactional
    public int deactivateReviewsByProductId(String productId) {
        int count = reviewRepository.deactivateReviewsByProductId(productId);
        log.info("Deactivated {} reviews for deleted productId={}", count, productId);
        return count;
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private ReviewJpaEntity findById(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ReviewNotFoundException("Review not found: " + id));
    }

    private void checkOwnership(ReviewJpaEntity entity, Long userId) {
        if (!entity.getUserId().equals(userId)) {
            throw new ReviewAccessDeniedException("Access denied: review does not belong to user " + userId);
        }
    }

    /** Fix #6: service-layer admin check — throws if caller is not admin. */
    private void requireAdmin(boolean isAdmin) {
        if (!isAdmin) {
            throw new ReviewAccessDeniedException("Admin role required for this operation");
        }
    }

    /**
     * Fix #3: profanity filter — rejects content containing known offensive words.
     * Checks are case-insensitive word-boundary matches.
     */
    private void validateContent(String title, String comment) {
        if (title != null && containsProfanity(title)) {
            throw new IllegalArgumentException("Review title contains inappropriate content");
        }
        if (comment != null && containsProfanity(comment)) {
            throw new IllegalArgumentException("Review comment contains inappropriate content");
        }
    }

    private boolean containsProfanity(String text) {
        // Split on non-word characters and check each token case-insensitively
        String[] words = text.toLowerCase().split("[\\W_]+");
        for (String word : words) {
            if (PROFANITY_LIST.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Fix #2: calls catalog-service to verify the product exists and is active.
     * If catalog-service is unavailable, logs a warning and allows the review through.
     *
     * @return initial status string to use (always STATUS_PENDING at this stage)
     */
    private String verifyProductAndGetStatus(String productId) {
        try {
            boolean exists = productServiceClient.isProductActiveAndExists(productId);
            if (!exists) {
                throw new IllegalArgumentException("Product not found: " + productId);
            }
        } catch (ServiceUnavailableException e) {
            log.warn("Catalog service unavailable — skipping product existence check for productId={}", productId);
        }
        return STATUS_PENDING;
    }

    /**
     * Fix #1: calls order-service to confirm the user purchased the product.
     * If the service is unavailable, the review is saved as UNVERIFIED_PURCHASE
     * rather than blocking the user entirely.
     */
    private String verifyPurchaseAndMaybeUpgradeStatus(Long userId, String productId, String currentStatus) {
        try {
            boolean purchased = orderServiceClient.hasUserPurchasedProduct(userId, productId);
            if (!purchased) {
                throw new IllegalArgumentException("Cannot review a product you haven't purchased");
            }
        } catch (ServiceUnavailableException e) {
            log.warn("Order service unavailable — marking review as UNVERIFIED_PURCHASE for userId={} productId={}",
                    userId, productId);
            return STATUS_UNVERIFIED_PURCHASE;
        }
        return currentStatus;
    }

    private ReviewDTO toDTO(ReviewJpaEntity entity) {
        return ReviewDTO.builder()
                .id(entity.getId())
                .productId(entity.getProductId())
                .userId(entity.getUserId())
                .rating(entity.getRating())
                .title(entity.getTitle())
                .comment(entity.getComment())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private PageResponse<ReviewDTO> toPageResponse(Page<ReviewJpaEntity> page) {
        return PageResponse.<ReviewDTO>builder()
                .content(page.getContent().stream().map(this::toDTO).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }
}
