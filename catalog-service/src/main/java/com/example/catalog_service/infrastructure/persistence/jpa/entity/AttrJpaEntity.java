package com.example.catalog_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Product attribute definition (Color, Size, Material, etc.)
 */
@Entity
@Table(name = "attrs", indexes = {
    @Index(name = "idx_attr_code", columnList = "code", unique = true)
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AttrJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code; // color, size, material

    @Column(nullable = false, length = 100)
    private String name; // Color, Size, Material

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String type = "SELECT"; // SELECT, TEXT, NUMBER

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    @OneToMany(mappedBy = "attr", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    @Builder.Default
    private List<AttrValJpaEntity> values = new ArrayList<>();

    public void addValue(AttrValJpaEntity val) {
        values.add(val);
        val.setAttr(this);
    }
}
