package com.example.catalog_service.application.command.attr;

import com.example.catalog_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CreateAttrCommand implements Command<Long> {
    private String code;
    private String name;
    private String type;
    private List<ValCmd> values;

    @Getter
    @Builder
    public static class ValCmd {
        private String val;
        private String code;
    }
}
