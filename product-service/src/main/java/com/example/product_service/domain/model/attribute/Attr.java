package com.example.product_service.domain.model.attribute;

import com.example.product_service.domain.model.attribute.valueobject.AttrId;
import com.example.product_service.domain.model.attribute.valueobject.AttrType;
import lombok.Builder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Attribute definition (e.g., "Color", "Size", "Material").
 * Aggregate Root for attributes.
 */
@Getter
@Builder
public class Attr {
    private AttrId id;
    private String code;
    private String name;
    private AttrType type;
    private Integer sortOrder;

    @Builder.Default
    private List<AttrVal> values = new ArrayList<>();

    // === Factory Methods ===
    public static Attr create(String code, String name, AttrType type) {
        return Attr.builder()
            .code(code)
            .name(name)
            .type(type)
            .sortOrder(0)
            .values(new ArrayList<>())
            .build();
    }

    // === Business Methods ===
    public void addValue(AttrVal val) {
        this.values.add(val);
    }

    public void removeValue(Long valId) {
        this.values.removeIf(v -> v.getId().equals(valId));
    }

    public void update(String name, AttrType type, Integer sortOrder) {
        if (name != null) this.name = name;
        if (type != null) this.type = type;
        if (sortOrder != null) this.sortOrder = sortOrder;
    }

    public List<AttrVal> getValues() {
        return Collections.unmodifiableList(values);
    }

    public boolean allowsFreeText() {
        return type.allowsFreeText();
    }
}
