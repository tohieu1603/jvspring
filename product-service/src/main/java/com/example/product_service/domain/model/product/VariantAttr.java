package com.example.product_service.domain.model.product;

import lombok.Builder;
import lombok.Getter;

/**
 * Variant attribute - links variant to attribute value.
 */
@Getter
@Builder
public class VariantAttr {
    private Long id;
    private Long attrId;
    private String attrCode;
    private String attrName;
    private Long valId;
    private String valText;

    public String getDisplayValue() {
        return valText != null ? valText : "";
    }
}
