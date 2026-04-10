package com.example.wishlist_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.wishlist_service.application.dto.AddToWishlistRequest;
import com.example.wishlist_service.application.dto.WishlistItemDTO;
import com.example.wishlist_service.application.dto.WishlistPageResponse;
import com.example.wishlist_service.application.service.WishlistApplicationService;
import com.example.wishlist_service.domain.entity.WishlistItemJpaEntity;
import com.example.wishlist_service.domain.repository.WishlistRepository;
import com.example.wishlist_service.exception.DuplicateWishlistItemException;
import com.example.wishlist_service.exception.ProductValidationException;
import com.example.wishlist_service.exception.WishlistItemNotFoundException;
import com.example.wishlist_service.exception.WishlistSizeLimitExceededException;
import com.example.wishlist_service.infrastructure.client.ProductServiceClient;
import com.example.wishlist_service.infrastructure.client.ProductServiceClient.ProductInfo;
import com.microservices.common.dto.PageResponse;

@ExtendWith(MockitoExtension.class)
class WishlistApplicationServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @InjectMocks
    private WishlistApplicationService wishlistService;

    private WishlistItemJpaEntity sampleEntity;

    @BeforeEach
    void setUp() {
        sampleEntity = WishlistItemJpaEntity.builder()
                .id(1L)
                .userId(42L)
                .productId("prod-001")
                .productName("Test Product")
                .productImageUrl("https://example.com/img.jpg")
                .productPrice(new BigDecimal("99.99"))
                .createdAt(Instant.now())
                .build();

        // Inject @Value field that @InjectMocks cannot set
        ReflectionTestUtils.setField(wishlistService, "productDataStaleHours", 24);
    }

    // -------------------------------------------------------------------------
    // addToWishlist
    // -------------------------------------------------------------------------

    @Test
    void addToWishlist_success() {
        AddToWishlistRequest request = AddToWishlistRequest.builder()
                .productId("prod-001")
                .productName("Test Product")
                .productImageUrl("https://example.com/img.jpg")
                .productPrice(new BigDecimal("99.99"))
                .build();

        when(wishlistRepository.countByUserId(42L)).thenReturn(0L);
        // Active product in catalog
        when(productServiceClient.getProduct("prod-001"))
                .thenReturn(new ProductInfo("prod-001", "Test Product", new BigDecimal("99.99"),
                        "https://example.com/img.jpg", true));
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(false);
        when(wishlistRepository.save(any())).thenReturn(sampleEntity);

        WishlistItemDTO result = wishlistService.addToWishlist(42L, request);

        assertThat(result.getProductId()).isEqualTo("prod-001");
        assertThat(result.getUserId()).isEqualTo(42L);
        verify(wishlistRepository).save(any());
    }

    @Test
    void addToWishlist_throwsDuplicate_whenAlreadyExists() {
        AddToWishlistRequest request = AddToWishlistRequest.builder()
                .productId("prod-001")
                .build();

        when(wishlistRepository.countByUserId(42L)).thenReturn(0L);
        when(productServiceClient.getProduct("prod-001"))
                .thenReturn(new ProductInfo("prod-001", "Test Product", BigDecimal.TEN, null, true));
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(true);

        assertThatThrownBy(() -> wishlistService.addToWishlist(42L, request))
                .isInstanceOf(DuplicateWishlistItemException.class);
    }

    @Test
    void addToWishlist_idempotent_onRaceConditionDuplicate() {
        // DB constraint fires after the pre-check passes (concurrent insert window)
        AddToWishlistRequest request = AddToWishlistRequest.builder()
                .productId("prod-001")
                .build();

        when(wishlistRepository.countByUserId(42L)).thenReturn(0L);
        when(productServiceClient.getProduct("prod-001"))
                .thenReturn(new ProductInfo("prod-001", "X", BigDecimal.ONE, null, true));
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(false);
        when(wishlistRepository.save(any())).thenThrow(new DataIntegrityViolationException("uk violation"));
        when(wishlistRepository.findByUserIdAndProductId(42L, "prod-001"))
                .thenReturn(Optional.of(sampleEntity));

        WishlistItemDTO result = wishlistService.addToWishlist(42L, request);

        assertThat(result.getProductId()).isEqualTo("prod-001");
    }

    @Test
    void addToWishlist_throwsSizeLimit_whenFull() {
        AddToWishlistRequest request = AddToWishlistRequest.builder().productId("prod-new").build();
        when(wishlistRepository.countByUserId(42L)).thenReturn(200L);

        assertThatThrownBy(() -> wishlistService.addToWishlist(42L, request))
                .isInstanceOf(WishlistSizeLimitExceededException.class)
                .hasMessageContaining("200");

        verify(productServiceClient, never()).getProduct(any());
        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_throwsProductValidation_whenProductInactive() {
        AddToWishlistRequest request = AddToWishlistRequest.builder().productId("prod-001").build();
        when(wishlistRepository.countByUserId(42L)).thenReturn(0L);
        when(productServiceClient.getProduct("prod-001"))
                .thenReturn(new ProductInfo("prod-001", "X", BigDecimal.ONE, null, false));

        assertThatThrownBy(() -> wishlistService.addToWishlist(42L, request))
                .isInstanceOf(ProductValidationException.class)
                .hasMessageContaining("prod-001");

        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void addToWishlist_allowsAdd_whenCatalogUnavailable() {
        // Graceful degradation: catalog returns null (unavailable), add proceeds
        AddToWishlistRequest request = AddToWishlistRequest.builder()
                .productId("prod-001")
                .productName("Test Product")
                .build();

        when(wishlistRepository.countByUserId(42L)).thenReturn(0L);
        when(productServiceClient.getProduct("prod-001")).thenReturn(null);
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(false);
        when(wishlistRepository.save(any())).thenReturn(sampleEntity);

        WishlistItemDTO result = wishlistService.addToWishlist(42L, request);

        assertThat(result.getProductId()).isEqualTo("prod-001");
    }

    // -------------------------------------------------------------------------
    // removeFromWishlist
    // -------------------------------------------------------------------------

    @Test
    void removeFromWishlist_success() {
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(true);

        wishlistService.removeFromWishlist(42L, "prod-001");

        verify(wishlistRepository).deleteByUserIdAndProductId(42L, "prod-001");
    }

    @Test
    void removeFromWishlist_throwsNotFound_whenNotExists() {
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-999")).thenReturn(false);

        assertThatThrownBy(() -> wishlistService.removeFromWishlist(42L, "prod-999"))
                .isInstanceOf(WishlistItemNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // getMyWishlist
    // -------------------------------------------------------------------------

    @Test
    void getMyWishlist_returnsPageResponse_withNoWarnings_whenAllProductsActive() {
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);
        when(productServiceClient.getActiveProducts(anyCollection()))
                .thenReturn(List.of(new ProductInfo("prod-001", "Test Product",
                        new BigDecimal("99.99"), null, true)));

        WishlistPageResponse result = wishlistService.getMyWishlist(42L, 0, 20);

        assertThat(result.getPage().getContent()).hasSize(1);
        assertThat(result.getPage().getTotalElements()).isEqualTo(1);
        assertThat(result.getWarnings()).isEmpty();
    }

    @Test
    void getMyWishlist_filtersInactiveProducts_andAddsWarning() {
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);
        // Catalog returns empty list → product is inactive/deleted
        when(productServiceClient.getActiveProducts(anyCollection()))
                .thenReturn(Collections.emptyList());

        WishlistPageResponse result = wishlistService.getMyWishlist(42L, 0, 20);

        assertThat(result.getPage().getContent()).isEmpty();
        assertThat(result.getWarnings()).hasSize(1);
        assertThat(result.getWarnings().get(0)).contains("prod-001");
    }

    @Test
    void getMyWishlist_returnsAllItems_whenCatalogUnavailable() {
        // Graceful degradation: getActiveProducts returns null
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);
        when(productServiceClient.getActiveProducts(anyCollection())).thenReturn(null);

        WishlistPageResponse result = wishlistService.getMyWishlist(42L, 0, 20);

        assertThat(result.getPage().getContent()).hasSize(1);
        assertThat(result.getWarnings()).isEmpty();
    }

    // -------------------------------------------------------------------------
    // isInWishlist / getWishlistCount
    // -------------------------------------------------------------------------

    @Test
    void isInWishlist_returnsTrue_whenExists() {
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-001")).thenReturn(true);
        assertThat(wishlistService.isInWishlist(42L, "prod-001")).isTrue();
    }

    @Test
    void isInWishlist_returnsFalse_whenNotExists() {
        when(wishlistRepository.existsByUserIdAndProductId(42L, "prod-999")).thenReturn(false);
        assertThat(wishlistService.isInWishlist(42L, "prod-999")).isFalse();
    }

    @Test
    void getWishlistCount_returnsCount() {
        when(wishlistRepository.countByUserId(42L)).thenReturn(5L);
        assertThat(wishlistService.getWishlistCount(42L)).isEqualTo(5L);
    }

    // -------------------------------------------------------------------------
    // clearWishlist
    // -------------------------------------------------------------------------

    @Test
    void clearWishlist_deletesAllItems() {
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);

        wishlistService.clearWishlist(42L);

        verify(wishlistRepository).deleteAll(List.of(sampleEntity));
    }

    // -------------------------------------------------------------------------
    // refreshProductData
    // -------------------------------------------------------------------------

    @Test
    void refreshProductData_updatesChangedFields_andReturnsCount() {
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);
        // Catalog returns updated price
        when(productServiceClient.getProduct("prod-001"))
                .thenReturn(new ProductInfo("prod-001", "Test Product", new BigDecimal("129.99"),
                        "https://example.com/img.jpg", true));

        int updated = wishlistService.refreshProductData(42L);

        assertThat(updated).isEqualTo(1);
        verify(wishlistRepository).save(sampleEntity);
    }

    @Test
    void refreshProductData_skipsItem_whenCatalogUnavailable() {
        Page<WishlistItemJpaEntity> page = new PageImpl<>(List.of(sampleEntity));
        when(wishlistRepository.findByUserId(eq(42L), any(Pageable.class))).thenReturn(page);
        when(productServiceClient.getProduct("prod-001")).thenReturn(null);

        int updated = wishlistService.refreshProductData(42L);

        assertThat(updated).isZero();
        verify(wishlistRepository, never()).save(any());
    }

    // -------------------------------------------------------------------------
    // removeByProductId
    // -------------------------------------------------------------------------

    @Test
    void removeByProductId_removesAllEntriesForProduct() {
        when(wishlistRepository.findByProductId("prod-001")).thenReturn(List.of(sampleEntity));

        int removed = wishlistService.removeByProductId("prod-001");

        assertThat(removed).isEqualTo(1);
        verify(wishlistRepository).deleteByProductId("prod-001");
    }

    @Test
    void removeByProductId_returnsZero_whenNoEntries() {
        when(wishlistRepository.findByProductId("prod-none")).thenReturn(Collections.emptyList());

        int removed = wishlistService.removeByProductId("prod-none");

        assertThat(removed).isZero();
        verify(wishlistRepository, never()).deleteByProductId(any());
    }
}
