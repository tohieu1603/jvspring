package com.example.cart_service.domain;

import com.example.cart_service.exception.CartLimitExceededException;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cart_items",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "variant_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItem {

    /** Maximum quantity allowed per cart line-item. */
    public static final int MAX_QUANTITY = 999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private String productName;

    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Column(name = "variant_sku")
    private String variantSku;

    @Column(name = "variant_image")
    private String variantImage;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public void increaseQuantity(int amount) {
        int updated = this.quantity + amount;
        if (updated > MAX_QUANTITY) {
            throw new CartLimitExceededException(
                    "Quantity cannot exceed " + MAX_QUANTITY + " per item");
        }
        this.quantity = updated;
    }

    public void decreaseQuantity(int amount) {
        if (this.quantity - amount < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        this.quantity -= amount;
    }

    public void updateQuantity(int newQuantity) {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (newQuantity > MAX_QUANTITY) {
            throw new CartLimitExceededException(
                    "Quantity cannot exceed " + MAX_QUANTITY + " per item");
        }
        this.quantity = newQuantity;
    }
}
