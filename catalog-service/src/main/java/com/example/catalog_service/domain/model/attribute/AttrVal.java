package com.example.catalog_service.domain.model.attribute;

import lombok.Builder;
import lombok.Getter;

/**
 * Predefined attribute value (e.g., "Red", "Blue", "S", "M", "L").
 */
@Getter
@Builder
public class AttrVal {
    private Long id;
    private Long attrId;
    private String val;
    private String code;
    private Integer sortOrder;

    public static AttrVal create(Long attrId, String val, String code) {
        return AttrVal.builder()
            .attrId(attrId)
            .val(val)
            .code(code != null ? code : val.toUpperCase().replaceAll("\\s+", "_"))
            .sortOrder(0)
            .build();
    }
}
