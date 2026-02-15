package com.example.product_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Variant's attribute values.
 * Links variant to its attribute values (e.g., this SKU is Red + Size M)
 */
@Entity
@Table(name = "variant_attrs", indexes = {
    @Index(name = "idx_varattr_var", columnList = "var_id"),
    @Index(name = "idx_varattr_attr", columnList = "attr_id")
}, uniqueConstraints = {
    @UniqueConstraint(columnNames = {"var_id", "attr_id"})
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class VariantAttrJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "var_id", nullable = false)
    private VariantJpaEntity variant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attr_id", nullable = false)
    private AttrJpaEntity attr;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "val_id")
    private AttrValJpaEntity attrVal; // for SELECT type

    @Column(name = "val_text", length = 200)
    private String valText; // for TEXT/NUMBER type

    public String getDisplayValue() {
        return attrVal != null ? attrVal.getVal() : valText;
    }
}
