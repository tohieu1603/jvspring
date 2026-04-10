package com.example.cart_service.application.service;

import com.example.cart_service.application.dto.*;
import com.example.cart_service.domain.CartItem;
import com.example.cart_service.exception.CartItemNotFoundException;
import com.example.cart_service.exception.CartLimitExceededException;
import com.example.cart_service.exception.ProductNotFoundException;
import com.example.cart_service.exception.ServiceUnavailableException;
import com.example.cart_service.infrastructure.client.InventoryServiceClient;
import com.example.cart_service.infrastructure.client.ProductServiceClient;
import com.example.cart_service.infrastructure.persistence.CartItemRepository;
import com.example.cart_service.infrastructure.redis.CartCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartApplicationServiceTest {

    @Mock private CartItemRepository cartItemRepository;
    @Mock private ProductServiceClient productServiceClient;
    @Mock private InventoryServiceClient inventoryServiceClient;
    @Mock private CartCacheService cartCacheService;

    @InjectMocks
    private CartApplicationService service;

    private static final Long USER_ID = 1L;
    private static final Long PROD_1  = 10L;
    private static final Long PROD_2  = 20L;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxCartItems", 50);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ProductDTO activeProduct(Long id, String name, BigDecimal price) {
        return ProductDTO.builder().id(id).name(name).price(price).active(true).build();
    }

    private CartItem cartItem(Long id, Long userId, Long productId, BigDecimal price, int qty) {
        return CartItem.builder()
                .id(id).userId(userId).productId(productId)
                .productName("Product " + productId)
                .unitPrice(price).quantity(qty).build();
    }

    /** Stubs repository + catalog-service so buildCartFromDb succeeds for the given items. */
    private void stubCartFromDb(Long userId, List<CartItem> items) {
        when(cartItemRepository.findByUserId(userId)).thenReturn(items);
        for (CartItem item : items) {
            when(productServiceClient.tryGetProduct(item.getProductId()))
                    .thenReturn(Optional.of(activeProduct(item.getProductId(),
                            item.getProductName(), item.getUnitPrice())));
        }
    }

    // ------------------------------------------------------------------
    // addToCart — new item
    // ------------------------------------------------------------------

    @Test
    void testAddToCartNewItem() {
        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(activeProduct(PROD_1, "Widget", new BigDecimal("99.00")));
        when(inventoryServiceClient.hasStock(PROD_1)).thenReturn(true);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.empty());
        when(cartItemRepository.countByUserIdWithLock(USER_ID)).thenReturn(0);
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        CartItem saved = cartItem(1L, USER_ID, PROD_1, new BigDecimal("99.00"), 2);
        stubCartFromDb(USER_ID, List.of(saved));

        AddToCartRequest req = AddToCartRequest.builder()
                .productId(PROD_1).quantity(2).build();

        CartDTO result = service.addToCart(USER_ID, req);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getTotalItems()).isEqualTo(2);
        verify(cartItemRepository).save(any(CartItem.class));
        verify(cartCacheService).invalidateCart(USER_ID);
    }

    // ------------------------------------------------------------------
    // Fix 2 — existing item keeps original price on quantity increment
    // ------------------------------------------------------------------

    @Test
    void testAddToCartExistingItemKeepsOriginalPrice() {
        BigDecimal originalPrice = new BigDecimal("99.00");
        BigDecimal newPrice      = new BigDecimal("129.00"); // price changed upstream

        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(activeProduct(PROD_1, "Widget", newPrice));
        when(inventoryServiceClient.hasStock(PROD_1)).thenReturn(true);

        CartItem existing = cartItem(1L, USER_ID, PROD_1, originalPrice, 3);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.of(existing));
        when(cartItemRepository.save(any())).thenReturn(existing);
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        CartItem updated = cartItem(1L, USER_ID, PROD_1, originalPrice, 5);
        stubCartFromDb(USER_ID, List.of(updated));

        service.addToCart(USER_ID, AddToCartRequest.builder()
                .productId(PROD_1).quantity(2).build());

        // Price must remain at original — NOT overwritten with newPrice
        assertThat(existing.getUnitPrice()).isEqualByComparingTo(originalPrice);
        assertThat(existing.getQuantity()).isEqualTo(5);
    }

    // ------------------------------------------------------------------
    // Fix 3 — domain enforces MAX_QUANTITY = 999
    // ------------------------------------------------------------------

    @Test
    void testIncreaseQuantityAboveMaxThrows() {
        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("10.00"), 998);
        assertThrows(CartLimitExceededException.class, () -> item.increaseQuantity(2));
    }

    @Test
    void testUpdateQuantityAboveMaxThrows() {
        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("10.00"), 1);
        assertThrows(CartLimitExceededException.class, () -> item.updateQuantity(1000));
    }

    // ------------------------------------------------------------------
    // Fix 4 — race condition: countByUserIdWithLock used (not unguarded count)
    // ------------------------------------------------------------------

    @Test
    void testCartMaxItemsLimitUsesLockedCount() {
        when(productServiceClient.getProduct(PROD_2))
                .thenReturn(activeProduct(PROD_2, "Gadget", new BigDecimal("199.00")));
        when(inventoryServiceClient.hasStock(PROD_2)).thenReturn(true);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_2))
                .thenReturn(Optional.empty());
        when(cartItemRepository.countByUserIdWithLock(USER_ID)).thenReturn(50);

        CartLimitExceededException ex = assertThrows(CartLimitExceededException.class,
                () -> service.addToCart(USER_ID, AddToCartRequest.builder()
                        .productId(PROD_2).quantity(1).build()));

        assertThat(ex.getMessage()).contains("50");
        verify(cartItemRepository, never()).save(any());
        // Ensure the un-locked count is NOT called for new-item path
        verify(cartItemRepository, never()).countByUserId(any());
    }

    // ------------------------------------------------------------------
    // Fix 5 — idempotency: duplicate key returns cached cart
    // ------------------------------------------------------------------

    @Test
    void testIdempotencyKeyReturnsCachedCart() {
        String idemKey = "client-req-abc123";
        CartDTO cached = CartDTO.builder().userId(USER_ID).items(List.of())
                .totalItems(0).totalAmount(BigDecimal.ZERO).build();

        when(cartCacheService.getIdempotencyResult(idemKey)).thenReturn(Optional.of(cached));

        CartDTO result = service.addToCart(USER_ID, AddToCartRequest.builder()
                .productId(PROD_1).quantity(1).idempotencyKey(idemKey).build());

        assertThat(result).isSameAs(cached);
        verify(productServiceClient, never()).getProduct(any());
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void testIdempotencyKeyStoredAfterFirstAdd() {
        String idemKey = "client-req-xyz789";

        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(activeProduct(PROD_1, "Widget", new BigDecimal("99.00")));
        when(inventoryServiceClient.hasStock(PROD_1)).thenReturn(true);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.empty());
        when(cartItemRepository.countByUserIdWithLock(USER_ID)).thenReturn(0);
        when(cartItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());
        when(cartCacheService.getIdempotencyResult(idemKey)).thenReturn(Optional.empty());

        stubCartFromDb(USER_ID, List.of(
                cartItem(1L, USER_ID, PROD_1, new BigDecimal("99.00"), 1)));

        service.addToCart(USER_ID, AddToCartRequest.builder()
                .productId(PROD_1).quantity(1).idempotencyKey(idemKey).build());

        verify(cartCacheService).storeIdempotencyResult(eq(idemKey), any(CartDTO.class));
    }

    // ------------------------------------------------------------------
    // Fix 6 — out-of-stock blocks add; unavailable service warns
    // ------------------------------------------------------------------

    @Test
    void testAddToCartOutOfStockThrows() {
        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(activeProduct(PROD_1, "Widget", new BigDecimal("99.00")));
        when(inventoryServiceClient.hasStock(PROD_1)).thenReturn(false);

        assertThrows(ServiceUnavailableException.class,
                () -> service.addToCart(USER_ID, AddToCartRequest.builder()
                        .productId(PROD_1).quantity(1).build()));
        verify(cartItemRepository, never()).save(any());
    }

    @Test
    void testAddToCartInventoryUnavailableAddsWithWarning() {
        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(activeProduct(PROD_1, "Widget", new BigDecimal("99.00")));
        when(inventoryServiceClient.hasStock(PROD_1)).thenReturn(null); // service unreachable
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.empty());
        when(cartItemRepository.countByUserIdWithLock(USER_ID)).thenReturn(0);
        when(cartItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        stubCartFromDb(USER_ID, List.of(
                cartItem(1L, USER_ID, PROD_1, new BigDecimal("99.00"), 1)));

        CartDTO result = service.addToCart(USER_ID, AddToCartRequest.builder()
                .productId(PROD_1).quantity(1).build());

        assertThat(result.getWarnings()).anyMatch(w -> w.contains("could not be verified"));
    }

    // ------------------------------------------------------------------
    // Fix 1 — getCart re-validates; inactive product filtered + warning
    // ------------------------------------------------------------------

    @Test
    void testGetCartFiltersInactiveProducts() {
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        CartItem activeItem = cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 2);
        CartItem staleItem  = cartItem(2L, USER_ID, PROD_2, new BigDecimal("30.00"), 1);
        when(cartItemRepository.findByUserId(USER_ID)).thenReturn(List.of(activeItem, staleItem));

        when(productServiceClient.tryGetProduct(PROD_1))
                .thenReturn(Optional.of(activeProduct(PROD_1, "Widget", new BigDecimal("50.00"))));
        when(productServiceClient.tryGetProduct(PROD_2))
                .thenReturn(Optional.of(ProductDTO.builder()
                        .id(PROD_2).name("Gone").price(new BigDecimal("30.00")).active(false).build()));

        CartDTO result = service.getCart(USER_ID);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getProductId()).isEqualTo(PROD_1);
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("Gone"));
        verify(cartItemRepository).deleteByUserIdAndProductId(USER_ID, PROD_2);
    }

    @Test
    void testGetCartProductServiceUnavailableKeepsItem() {
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 1);
        when(cartItemRepository.findByUserId(USER_ID)).thenReturn(List.of(item));
        when(productServiceClient.tryGetProduct(PROD_1)).thenReturn(Optional.empty());

        CartDTO result = service.getCart(USER_ID);

        // Item kept, warning added, no delete
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getWarnings()).anyMatch(w -> w.contains("Could not verify"));
        verify(cartItemRepository, never()).deleteByUserIdAndProductId(any(), any());
    }

    // ------------------------------------------------------------------
    // updateCartItem
    // ------------------------------------------------------------------

    @Test
    void testUpdateCartItemQuantity() {
        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 3);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.of(item));
        when(cartItemRepository.save(any())).thenReturn(item);
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());

        stubCartFromDb(USER_ID, List.of(cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 7)));

        UpdateCartItemRequest req = new UpdateCartItemRequest();
        req.setQuantity(7);

        CartDTO result = service.updateCartItem(USER_ID, PROD_1, req);

        assertThat(item.getQuantity()).isEqualTo(7);
        assertThat(result.getTotalItems()).isEqualTo(7);
        verify(cartItemRepository).save(item);
    }

    @Test
    void testUpdateCartItemQuantityZeroDeletesItem() {
        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 3);
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, PROD_1))
                .thenReturn(Optional.of(item));
        when(cartCacheService.getCachedCart(USER_ID)).thenReturn(Optional.empty());
        when(cartItemRepository.findByUserId(USER_ID)).thenReturn(List.of());

        UpdateCartItemRequest req = new UpdateCartItemRequest();
        req.setQuantity(0);

        CartDTO result = service.updateCartItem(USER_ID, PROD_1, req);

        verify(cartItemRepository).delete(item);
        verify(cartItemRepository, never()).save(any());
        assertThat(result.getItems()).isEmpty();
    }

    @Test
    void testUpdateCartItemNotFound() {
        when(cartItemRepository.findByUserIdAndProductIdWithLock(USER_ID, 999L))
                .thenReturn(Optional.empty());

        UpdateCartItemRequest req = new UpdateCartItemRequest();
        req.setQuantity(2);

        assertThrows(CartItemNotFoundException.class,
                () -> service.updateCartItem(USER_ID, 999L, req));
    }

    // ------------------------------------------------------------------
    // removeFromCart / clearCart
    // ------------------------------------------------------------------

    @Test
    void testRemoveFromCart() {
        CartItem item = cartItem(1L, USER_ID, PROD_1, new BigDecimal("50.00"), 2);
        when(cartItemRepository.findByUserIdAndProductId(USER_ID, PROD_1))
                .thenReturn(Optional.of(item));
        doNothing().when(cartItemRepository).deleteByUserIdAndProductId(USER_ID, PROD_1);

        service.removeFromCart(USER_ID, PROD_1);

        verify(cartItemRepository).deleteByUserIdAndProductId(USER_ID, PROD_1);
        verify(cartCacheService).invalidateCart(USER_ID);
    }

    @Test
    void testRemoveFromCartItemNotFound() {
        when(cartItemRepository.findByUserIdAndProductId(USER_ID, 999L))
                .thenReturn(Optional.empty());

        assertThrows(CartItemNotFoundException.class,
                () -> service.removeFromCart(USER_ID, 999L));
        verify(cartItemRepository, never()).deleteByUserIdAndProductId(any(), any());
    }

    @Test
    void testClearCart() {
        doNothing().when(cartItemRepository).deleteByUserId(USER_ID);

        service.clearCart(USER_ID);

        verify(cartItemRepository).deleteByUserId(USER_ID);
        verify(cartCacheService).invalidateCart(USER_ID);
    }

    // ------------------------------------------------------------------
    // inactive product rejected at add time
    // ------------------------------------------------------------------

    @Test
    void testAddToCartInactiveProductThrows() {
        when(productServiceClient.getProduct(PROD_1))
                .thenReturn(ProductDTO.builder()
                        .id(PROD_1).name("Discontinued").price(new BigDecimal("10.00")).active(false).build());

        assertThrows(ProductNotFoundException.class,
                () -> service.addToCart(USER_ID, AddToCartRequest.builder()
                        .productId(PROD_1).quantity(1).build()));
        verify(cartItemRepository, never()).save(any());
    }
}
