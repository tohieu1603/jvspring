package com.example.catalog_service.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class CreateAttrRequest {

    @NotBlank @Size(max = 50)
    private String code;

    @NotBlank @Size(max = 100)
    private String name;

    private String type = "SELECT"; // SELECT, TEXT, NUMBER

    private Integer sortOrder = 0;

    @Valid
    private List<ValReq> values;

    @Data
    public static class ValReq {
        @NotBlank @Size(max = 100)
        private String val;

        @Size(max = 50)
        private String code;

        private Integer sortOrder = 0;
    }
}
