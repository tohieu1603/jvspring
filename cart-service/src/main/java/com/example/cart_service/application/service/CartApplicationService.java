package com.example.cart_service.application.service;

import com.example.cart_service.application.dto.*;
import com.example.cart_service.domain.CartItem;
import com.example.cart_service.exception.*;
import com.example.cart_service.infrastructure.client.CatalogGrpcClient;
import com.example.cart_service.infrastructure.client.InventoryServiceClient;
import com.example.cart_service.infrastructure.persistence.CartItemRepository;
import com.example.cart_service.infrastructure.redis.CartCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartApplicationService {

    private final CartItemRepository cartItemRepository;
    private final CatalogGrpcClient catalogGrpcClient;
    private final InventoryServiceClient inventoryServiceClient;
    private final CartCacheService cartCacheService;

    @Value("${cart.max-items:50}")
    private int maxCartItems;

    // ------------------------------------------------------------------
    // getCart — serves from cache; on miss rebuilds with variant re-validation
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public CartDTO getCart(Long userId) {
        return cartCacheService.getCachedCart(userId)
                .orElseGet(() -> {
                    CartDTO cart = buildCartFromDb(userId);
                    cartCacheService.cacheCart(userId, cart);
                    return cart;
                });
    }

    // ------------------------------------------------------------------
    // addToCart
    // ------------------------------------------------------------------

    @Transactional
    public CartDTO addToCart(Long userId, AddToCartRequest request) {
        log.info("Adding variant {} to cart for user {}", request.getVariantId(), userId);

        // Idempotency: return early if this key was already processed
        if (request.getIdempotencyKey() != null) {
            Optional<CartDTO> cached = cartCacheService.getIdempotencyResult(request.getIdempotencyKey());
            if (cached.isPresent()) {
                log.info("Idempotency hit for key {} — returning cached cart", request.getIdempotencyKey());
                return cached.get();
            }
        }

        // Validate variant is active via gRPC
        CatalogVariantDTO variant = catalogGrpcClient.getVariant(request.getVariantId());
        if (!variant.isActive()) {
            throw new ProductNotFoundException(request.getVariantId());
        }

        // Lightweight inventory check (non-blocking: null = service unavailable)
        List<String> addWarnings = new ArrayList<>();
        Boolean inStock = inventoryServiceClient.hasStock(variant.getVariantId());
        if (Boolean.FALSE.equals(inStock)) {
            throw new ServiceUnavailableException("Variant " + request.getVariantId() + " is out of stock");
        }
        if (inStock == null) {
            addWarnings.add("Inventory status for variant " + request.getVariantId()
                    + " could not be verified — item added optimistically");
        }

        // Pessimistic lock on the row to prevent concurrent duplicate inserts
        var existingItem = cartItemRepository.findByUserIdAndVariantIdWithLock(
                userId, request.getVariantId());

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            // Keep original unitPrice; do NOT overwrite with current price on quantity increment.
            item.increaseQuantity(request.getQuantity());
            cartItemRepository.save(item);
        } else {
            // Re-check count INSIDE the lock scope to close the race window
            int currentCount = cartItemRepository.countByUserIdWithLock(userId);
            if (currentCount >= maxCartItems) {
                throw new CartLimitExceededException(maxCartItems);
            }

            CartItem newItem = CartItem.builder()
                    .userId(userId)
                    .productId(variant.getProductId())
                    .productName(variant.getProductName())
                    .variantId(variant.getVariantId())
                    .variantSku(variant.getSku())
                    .variantImage(variant.getImg())
                    .unitPrice(variant.getEffectivePrice())
                    .quantity(request.getQuantity())
                    .build();
            cartItemRepository.save(newItem);
        }

        // Invalidate cache BEFORE returning, then rebuild and re-cache
        cartCacheService.invalidateCart(userId);
        CartDTO cart = buildCartFromDb(userId);
        cart.getWarnings().addAll(addWarnings);
        cartCacheService.cacheCart(userId, cart);

        // Record idempotency result after successful processing
        if (request.getIdempotencyKey() != null) {
            cartCacheService.storeIdempotencyResult(request.getIdempotencyKey(), cart);
        }

        return cart;
    }

    // ------------------------------------------------------------------
    // updateCartItem
    // ------------------------------------------------------------------

    @Transactional
    public CartDTO updateCartItem(Long userId, Long variantId, UpdateCartItemRequest request) {
        log.info("Updating cart item for user {} variant {} quantity {}",
                userId, variantId, request.getQuantity());

        CartItem item = cartItemRepository.findByUserIdAndVariantIdWithLock(userId, variantId)
                .orElseThrow(() -> new CartItemNotFoundException(userId, variantId));

        if (request.getQuantity() == 0) {
            cartItemRepository.delete(item);
        } else {
            item.updateQuantity(request.getQuantity());
            cartItemRepository.save(item);
        }

        // Invalidate, rebuild, re-cache
        cartCacheService.invalidateCart(userId);
        CartDTO cart = buildCartFromDb(userId);
        cartCacheService.cacheCart(userId, cart);
        return cart;
    }

    // ------------------------------------------------------------------
    // removeCartItem / clearCart
    // ------------------------------------------------------------------

    @Transactional
    public void removeFromCart(Long userId, Long variantId) {
        log.info("Removing variant {} from cart for user {}", variantId, userId);
        cartItemRepository.findByUserIdAndVariantId(userId, variantId)
                .orElseThrow(() -> new CartItemNotFoundException(userId, variantId));
        cartItemRepository.deleteByUserIdAndVariantId(userId, variantId);
        cartCacheService.invalidateCart(userId);
    }

    @Transactional
    public void clearCart(Long userId) {
        log.info("Clearing cart for user {}", userId);
        cartItemRepository.deleteByUserId(userId);
        cartCacheService.invalidateCart(userId);
    }

    // ------------------------------------------------------------------
    // cleanupInvalidItems: removes cart rows for inactive/deleted variants.
    // Called from buildCartFromDb (integrated cleanup on every cache-miss read)
    // and can also be invoked by a scheduled job for proactive housekeeping.
    // ------------------------------------------------------------------

    @Transactional
    public List<Long> cleanupInvalidItems(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserId(userId);
        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> removedVariantIds = new ArrayList<>();
        for (CartItem item : items) {
            Optional<CatalogVariantDTO> variant = catalogGrpcClient.tryGetVariant(item.getVariantId());
            // Only remove when the service confirmed the variant is inactive/deleted.
            // If tryGetVariant returned empty (service down) we keep the item.
            if (variant.isPresent() && !variant.get().isActive()) {
                log.info("Cleanup: removing inactive variant {} ({}) from cart for user {}",
                        item.getVariantId(), item.getProductName(), userId);
                cartItemRepository.deleteByUserIdAndVariantId(userId, item.getVariantId());
                removedVariantIds.add(item.getVariantId());
            }
        }

        return removedVariantIds;
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    /**
     * Builds CartDTO from DB with inline variant re-validation.
     *
     * Strategy per item:
     *   - Catalog service unavailable (tryGetVariant returns empty):
     *       keep item, add warning (graceful degradation).
     *   - Variant known inactive/deleted (isActive == false):
     *       delete row, exclude from DTO, add warning.
     *   - Variant active: include with attrs from gRPC response.
     */
    private CartDTO buildCartFromDb(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserId(userId);

        List<String> warnings = new ArrayList<>();
        List<CartItemDTO> itemDTOs = new ArrayList<>();

        for (CartItem item : items) {
            Optional<CatalogVariantDTO> variantOpt = catalogGrpcClient.tryGetVariant(item.getVariantId());

            if (variantOpt.isEmpty()) {
                // Catalog service unreachable — keep item with empty attrs, surface warning
                warnings.add("Could not verify variant " + item.getVariantId()
                        + " (" + item.getProductName() + ") — included as-is");
                itemDTOs.add(toCartItemDTO(item, Collections.emptyMap()));
            } else if (!variantOpt.get().isActive()) {
                // Variant confirmed inactive — remove from DB and exclude from response
                log.info("Filtered inactive variant {} ({}) from cart for user {}",
                        item.getVariantId(), item.getProductName(), userId);
                warnings.add("Item \"" + item.getProductName()
                        + "\" was removed because the variant is no longer available");
                cartItemRepository.deleteByUserIdAndVariantId(userId, item.getVariantId());
            } else {
                // Variant active — include with attrs
                Map<String, String> attrs = variantOpt.get().getAttrs() != null
                        ? variantOpt.get().getAttrs()
                        : Collections.emptyMap();
                itemDTOs.add(toCartItemDTO(item, attrs));
            }
        }

        BigDecimal total = itemDTOs.stream()
                .map(CartItemDTO::getSubtotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalQuantity = itemDTOs.stream()
                .mapToInt(dto -> dto.getQuantity() != null ? dto.getQuantity() : 0)
                .sum();

        return CartDTO.builder()
                .userId(userId)
                .items(itemDTOs)
                .totalItems(totalQuantity)
                .totalAmount(total)
                .warnings(warnings)
                .build();
    }

    private CartItemDTO toCartItemDTO(CartItem item, Map<String, String> attrs) {
        return CartItemDTO.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .variantId(item.getVariantId())
                .variantSku(item.getVariantSku())
                .variantImage(item.getVariantImage())
                .variantAttrs(attrs)
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .addedAt(item.getCreatedAt())
                .build();
    }
}
