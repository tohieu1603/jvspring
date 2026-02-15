package com.example.product_service.application.query.attr;

import com.example.product_service.application.dto.AttrDTO;
import com.example.product_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetAttrQuery implements Query<AttrDTO> {
    private Long attrId;
    private String code;
}
