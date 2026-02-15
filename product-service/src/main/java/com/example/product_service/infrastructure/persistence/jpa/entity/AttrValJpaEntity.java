package com.example.product_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Predefined attribute values (Red, Blue for Color; S, M, L for Size)
 */
@Entity
@Table(name = "attr_vals", indexes = {
    @Index(name = "idx_attrval_attr", columnList = "attr_id")
}, uniqueConstraints = {
    @UniqueConstraint(columnNames = {"attr_id", "val"})
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AttrValJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attr_id", nullable = false)
    private AttrJpaEntity attr;

    @Column(nullable = false, length = 100)
    private String val; // Red, Blue, S, M, L

    @Column(length = 50)
    private String code; // optional code: #FF0000

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;
}
