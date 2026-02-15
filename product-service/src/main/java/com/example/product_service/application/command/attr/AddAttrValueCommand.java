package com.example.product_service.application.command.attr;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AddAttrValueCommand implements Command<Void> {
    private Long attrId;
    private String val;
    private String code;
}
