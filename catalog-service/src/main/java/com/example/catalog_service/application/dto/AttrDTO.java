package com.example.catalog_service.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttrDTO {
    private Long id;
    private String code;
    private String name;
    private String type;
    private List<AttrValDTO> values;
}
