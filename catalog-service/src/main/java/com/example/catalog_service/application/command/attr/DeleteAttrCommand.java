package com.example.catalog_service.application.command.attr;

import com.example.catalog_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteAttrCommand implements Command<Void> {
    private Long attrId;
}
