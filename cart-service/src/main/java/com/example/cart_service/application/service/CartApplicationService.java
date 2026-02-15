package com.example.cart_service.application.service;

import com.example.cart_service.application.dto.*;
import com.example.cart_service.domain.CartItem;
import com.example.cart_service.exception.*;
import com.example.cart_service.infrastructure.client.ProductServiceClient;
import com.example.cart_service.infrastructure.persistence.CartItemRepository;
import com.example.cart_service.infrastructure.redis.CartCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartApplicationService {

    private final CartItemRepository cartItemRepository;
    private final ProductServiceClient productServiceClient;
    private final CartCacheService cartCacheService;

    @Value("${cart.max-items:50}")
    private int maxCartItems;

    @Transactional(readOnly = true)
    public CartDTO getCart(Long userId) {
        // Try cache first
        return cartCacheService.getCachedCart(userId)
                .orElseGet(() -> {
                    CartDTO cart = buildCartFromDb(userId);
                    cartCacheService.cacheCart(userId, cart);
                    return cart;
                });
    }

    @Transactional
    public CartDTO addToCart(Long userId, AddToCartRequest request) {
        log.info("Adding product {} to cart for user {}", request.getProductId(), userId);

        // Validate product exists and is active
        ProductDTO product = productServiceClient.getProduct(request.getProductId());
        if (product.getActive() == null || !product.getActive()) {
            throw new ProductNotFoundException(request.getProductId());
        }

        // Use pessimistic lock to prevent race condition
        var existingItem = cartItemRepository.findByUserIdAndProductIdWithLock(
                userId, request.getProductId());

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.increaseQuantity(request.getQuantity());
            item.setUnitPrice(product.getPrice()); // Update price
            cartItemRepository.save(item);
        } else {
            // Check cart limit
            int currentCount = cartItemRepository.countByUserId(userId);
            if (currentCount >= maxCartItems) {
                throw new CartLimitExceededException(maxCartItems);
            }

            CartItem newItem = CartItem.builder()
                    .userId(userId)
                    .productId(request.getProductId())
                    .productName(product.getName())
                    .unitPrice(product.getPrice())
                    .quantity(request.getQuantity())
                    .build();
            cartItemRepository.save(newItem);
        }

        // Invalidate cache and rebuild
        cartCacheService.invalidateCart(userId);
        CartDTO cart = buildCartFromDb(userId);
        cartCacheService.cacheCart(userId, cart);

        return cart;
    }

    @Transactional
    public CartDTO updateCartItem(Long userId, Long productId, UpdateCartItemRequest request) {
        log.info("Updating cart item for user {} product {} quantity {}",
                userId, productId, request.getQuantity());

        CartItem item = cartItemRepository.findByUserIdAndProductIdWithLock(userId, productId)
                .orElseThrow(() -> new CartItemNotFoundException(userId, productId));

        if (request.getQuantity() == 0) {
            cartItemRepository.delete(item);
        } else {
            item.updateQuantity(request.getQuantity());
            cartItemRepository.save(item);
        }

        // Invalidate cache and rebuild
        cartCacheService.invalidateCart(userId);
        CartDTO cart = buildCartFromDb(userId);
        cartCacheService.cacheCart(userId, cart);

        return cart;
    }

    @Transactional
    public void removeFromCart(Long userId, Long productId) {
        log.info("Removing product {} from cart for user {}", productId, userId);

        cartItemRepository.findByUserIdAndProductId(userId, productId)
                .orElseThrow(() -> new CartItemNotFoundException(userId, productId));

        cartItemRepository.deleteByUserIdAndProductId(userId, productId);
        cartCacheService.invalidateCart(userId);
    }

    @Transactional
    public void clearCart(Long userId) {
        log.info("Clearing cart for user {}", userId);
        cartItemRepository.deleteByUserId(userId);
        cartCacheService.invalidateCart(userId);
    }

    private CartDTO buildCartFromDb(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserId(userId);

        List<CartItemDTO> itemDTOs = items.stream()
                .map(this::toCartItemDTO)
                .toList();

        BigDecimal total = items.stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalQuantity = items.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        return CartDTO.builder()
                .userId(userId)
                .items(itemDTOs)
                .totalItems(totalQuantity)
                .totalAmount(total)
                .build();
    }

    private CartItemDTO toCartItemDTO(CartItem item) {
        return CartItemDTO.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .addedAt(item.getCreatedAt())
                .build();
    }
}
