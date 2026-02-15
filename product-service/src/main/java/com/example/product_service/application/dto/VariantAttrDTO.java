package com.example.product_service.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariantAttrDTO {
    private Long attrId;
    private String attrCode;
    private String attrName;
    private Long valId;
    private String val;
}
