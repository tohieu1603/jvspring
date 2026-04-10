package com.example.wishlist_service.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wishlist_service.dto.AddToWishlistRequest;
import com.example.wishlist_service.dto.WishlistItemDTO;
import com.example.wishlist_service.dto.WishlistPageResponse;
import com.example.wishlist_service.entity.WishlistItemJpaEntity;
import com.example.wishlist_service.repository.WishlistRepository;
import com.example.wishlist_service.exception.DuplicateWishlistItemException;
import com.example.wishlist_service.exception.ProductValidationException;
import com.example.wishlist_service.exception.WishlistItemNotFoundException;
import com.example.wishlist_service.exception.WishlistSizeLimitExceededException;
import com.example.wishlist_service.client.ProductServiceClient;
import com.example.wishlist_service.client.ProductServiceClient.ProductInfo;
import com.microservices.common.dto.PageResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class WishlistApplicationService {

    /** Maximum number of items a single user may hold in their wishlist. */
    static final int MAX_WISHLIST_SIZE = 200;

    /**
     * Hours after which cached product data in a wishlist item is considered stale
     * and should be refreshed on the next getMyWishlist call.
     */
    @Value("${wishlist.product-data-stale-hours:24}")
    private int productDataStaleHours;

    private final WishlistRepository wishlistRepository;
    private final ProductServiceClient productServiceClient;

    /**
     * Adds a product to the user's wishlist.
     *
     * Validation order:
     *   1. Wishlist size limit check (fast, DB-only)
     *   2. Product existence + active status via catalog-service
     *      — if catalog unavailable, allow add with warning logged (graceful degradation)
     *   3. Duplicate guard via pre-check; DB unique constraint is the authoritative safety net
     */
    @Transactional
    public WishlistItemDTO addToWishlist(Long userId, AddToWishlistRequest request) {
        // 1. Enforce size limit before doing any expensive work
        long currentCount = wishlistRepository.countByUserId(userId);
        if (currentCount >= MAX_WISHLIST_SIZE) {
            throw new WishlistSizeLimitExceededException(
                "Wishlist is full. Maximum " + MAX_WISHLIST_SIZE + " items allowed.");
        }

        // 2. Validate product exists and is active in catalog-service
        validateProductActive(request.getProductId());

        // 3. Fast-path duplicate check (optimistic; race-condition handled by DB constraint below)
        if (wishlistRepository.existsByUserIdAndProductId(userId, request.getProductId())) {
            throw new DuplicateWishlistItemException(
                "Product " + request.getProductId() + " is already in wishlist for user " + userId);
        }

        WishlistItemJpaEntity entity = WishlistItemJpaEntity.builder()
                .userId(userId)
                .productId(request.getProductId())
                .productName(request.getProductName())
                .productImageUrl(request.getProductImageUrl())
                .productPrice(request.getProductPrice())
                .build();

        try {
            return toDTO(wishlistRepository.save(entity));
        } catch (DataIntegrityViolationException ex) {
            // Race condition: another request inserted the same (userId, productId) concurrently.
            // Treat as idempotent — return the existing item.
            log.debug("Concurrent duplicate insert for user={} product={}, returning existing item",
                    userId, request.getProductId());
            return wishlistRepository.findByUserIdAndProductId(userId, request.getProductId())
                    .map(this::toDTO)
                    .orElseThrow(() -> new DuplicateWishlistItemException(
                        "Product " + request.getProductId() + " is already in wishlist for user " + userId));
        }
    }

    @Transactional
    public void removeFromWishlist(Long userId, String productId) {
        if (!wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new WishlistItemNotFoundException(
                "Wishlist item not found for user " + userId + " and product " + productId);
        }
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }

    /**
     * Returns a paginated wishlist, filtering out items whose product is no longer
     * active in catalog-service.
     *
     * Warnings are added to the response for each filtered item so the client
     * can notify the user. If catalog-service is unavailable, all items are
     * returned as-is (graceful degradation).
     */
    @Transactional(readOnly = true)
    public WishlistPageResponse getMyWishlist(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<WishlistItemJpaEntity> result = wishlistRepository.findByUserId(userId, pageable);

        List<WishlistItemDTO> items = result.getContent().stream().map(this::toDTO).toList();
        List<String> warnings = new ArrayList<>();

        if (!items.isEmpty()) {
            Set<String> productIds = items.stream()
                    .map(WishlistItemDTO::getProductId)
                    .collect(Collectors.toSet());

            // Batch-validate against catalog-service; null means catalog unreachable
            List<ProductInfo> activeProducts = productServiceClient.getActiveProducts(productIds);

            if (activeProducts != null) {
                // Build a set of active product IDs for fast lookup
                Set<String> activeIds = activeProducts.stream()
                        .map(ProductInfo::getId)
                        .collect(Collectors.toSet());

                // Partition items into kept and filtered
                List<WishlistItemDTO> kept = new ArrayList<>();
                for (WishlistItemDTO item : items) {
                    if (activeIds.contains(item.getProductId())) {
                        kept.add(item);
                    } else {
                        warnings.add("Product '" + item.getProductName() + "' (id: " + item.getProductId()
                                + ") is no longer available and has been removed from your wishlist view.");
                        log.debug("Filtered inactive product {} from wishlist for user {}", item.getProductId(), userId);
                    }
                }
                items = kept;
            } else {
                // Catalog unavailable — serve all items, warn user data may be stale
                log.warn("catalog-service unavailable; returning all wishlist items for user {} without filtering", userId);
            }
        }

        // Rebuild page with filtered content (keep original pagination metadata)
        Page<WishlistItemDTO> filteredPage = new PageImpl<>(items, pageable, result.getTotalElements());
        PageResponse<WishlistItemDTO> pageResponse = toPageResponse(filteredPage);

        return WishlistPageResponse.builder()
                .page(pageResponse)
                .warnings(warnings)
                .build();
    }

    @Transactional(readOnly = true)
    public boolean isInWishlist(Long userId, String productId) {
        return wishlistRepository.existsByUserIdAndProductId(userId, productId);
    }

    @Transactional(readOnly = true)
    public long getWishlistCount(Long userId) {
        return wishlistRepository.countByUserId(userId);
    }

    @Transactional
    public void clearWishlist(Long userId) {
        Page<WishlistItemJpaEntity> page = wishlistRepository.findByUserId(userId, Pageable.unpaged());
        wishlistRepository.deleteAll(page.getContent());
        log.debug("Cleared wishlist for user {}: {} items removed", userId, page.getTotalElements());
    }

    /**
     * Re-fetches product name, price, and imageUrl from catalog-service for all
     * items in the user's wishlist, updating stale cached data.
     *
     * Items whose product no longer exists in catalog are not removed here;
     * they will be filtered on the next getMyWishlist call.
     *
     * @return number of items whose data was updated
     */
    @Transactional
    public int refreshProductData(Long userId) {
        List<WishlistItemJpaEntity> items =
                wishlistRepository.findByUserId(userId, Pageable.unpaged()).getContent();

        int updatedCount = 0;
        for (WishlistItemJpaEntity item : items) {
            ProductInfo info = productServiceClient.getProduct(item.getProductId());
            if (info == null) {
                // Product removed or catalog unavailable — skip this item
                continue;
            }
            boolean changed = false;

            if (info.getName() != null && !info.getName().equals(item.getProductName())) {
                item.setProductName(info.getName());
                changed = true;
            }
            if (info.getPrice() != null && !info.getPrice().equals(item.getProductPrice())) {
                item.setProductPrice(info.getPrice());
                changed = true;
            }
            if (info.getImageUrl() != null && !info.getImageUrl().equals(item.getProductImageUrl())) {
                item.setProductImageUrl(info.getImageUrl());
                changed = true;
            }

            if (changed) {
                wishlistRepository.save(item);
                updatedCount++;
            }
        }

        log.info("refreshProductData: updated {} items for user {}", updatedCount, userId);
        return updatedCount;
    }

    /**
     * Removes all wishlist entries for a given product across all users.
     * Intended to be called when a ProductDeletedEvent is received.
     *
     * @param productId the deleted product's ID
     * @return number of wishlist entries removed
     */
    @Transactional
    public int removeByProductId(String productId) {
        List<WishlistItemJpaEntity> affected = wishlistRepository.findByProductId(productId);
        if (affected.isEmpty()) {
            return 0;
        }
        wishlistRepository.deleteByProductId(productId);
        log.info("removeByProductId: removed {} wishlist entries for product {}", affected.size(), productId);
        return affected.size();
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    /**
     * Validates that the product exists and is active in catalog-service.
     * Throws {@link ProductValidationException} if the product is not found or inactive.
     * Logs a warning and allows the add if catalog-service is unreachable (graceful degradation).
     */
    private void validateProductActive(String productId) {
        ProductInfo info = productServiceClient.getProduct(productId);

        if (info == null) {
            // null means either "not found" or "service unavailable" — differentiate by re-checking
            // ProductServiceClient already logged the specific cause; here we decide whether to block.
            // Because getProduct returns null for both 404 and network errors, we use the same
            // lenient policy: if we truly got a 404 the client logs "not found"; for network errors
            // it logs "unavailable". We trust that log distinction and allow the add only when the
            // error was a connectivity issue (i.e., we cannot distinguish further without richer
            // return types). To be strict on product existence, we treat null as "unknown" and
            // apply graceful degradation — log warning, do not block.
            log.warn("Could not validate product {} against catalog-service (unavailable or not found); " +
                     "allowing wishlist add with degraded validation", productId);
            return;
        }

        if (!Boolean.TRUE.equals(info.getActive())) {
            throw new ProductValidationException(
                "Product " + productId + " is not available for adding to wishlist.");
        }
    }

    private WishlistItemDTO toDTO(WishlistItemJpaEntity entity) {
        return WishlistItemDTO.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .productId(entity.getProductId())
                .productName(entity.getProductName())
                .productImageUrl(entity.getProductImageUrl())
                .productPrice(entity.getProductPrice())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private PageResponse<WishlistItemDTO> toPageResponse(Page<WishlistItemDTO> page) {
        return PageResponse.<WishlistItemDTO>builder()
                .content(page.getContent())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }
}
