package com.example.catalog_service.domain.model.product;

import com.example.catalog_service.domain.model.product.valueobject.*;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Variant (SKU) - represents a specific sellable item.
 * Part of Product aggregate.
 */
@Getter
@Builder
public class Variant {
    private VariantId id;
    private ProductId productId;
    private Sku sku;
    private Money price;
    private Money cost;
    private Money salePrice;
    private String image;
    private BigDecimal weight;
    private VariantStatus status;
    private Long version;

    @Builder.Default
    private Quantity quantity = Quantity.zero();

    @Builder.Default
    private List<VariantAttr> attrs = new ArrayList<>();

    public void updatePrice(Money price, Money cost, Money salePrice) {
        if (price != null) this.price = price;
        if (cost != null) this.cost = cost;
        if (salePrice != null) this.salePrice = salePrice;
    }

    public void updateQuantity(Quantity qty) {
        this.quantity = qty;
        if (qty.isZero()) {
            this.status = VariantStatus.OUT_OF_STOCK;
        } else if (this.status == VariantStatus.OUT_OF_STOCK) {
            this.status = VariantStatus.ACTIVE;
        }
    }

    public void adjustStock(int delta) {
        int newQty = this.quantity.value() + delta;
        if (newQty < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.quantity = Quantity.of(newQty);
        if (newQty == 0) {
            this.status = VariantStatus.OUT_OF_STOCK;
        } else if (this.status == VariantStatus.OUT_OF_STOCK) {
            this.status = VariantStatus.ACTIVE;
        }
    }

    public void activate() {
        if (!this.quantity.isZero()) {
            this.status = VariantStatus.ACTIVE;
        }
    }

    public void deactivate() {
        this.status = VariantStatus.INACTIVE;
    }

    public Money getEffectivePrice() {
        if (price == null) return salePrice;
        return salePrice != null && salePrice.amount().compareTo(price.amount()) < 0
            ? salePrice : price;
    }

    public boolean isAvailable() {
        return status.canSell() && !quantity.isZero();
    }

    public void addAttr(VariantAttr attr) {
        this.attrs.add(attr);
    }

    public List<VariantAttr> getAttrs() {
        return Collections.unmodifiableList(attrs);
    }
}
