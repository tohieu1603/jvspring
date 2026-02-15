package com.example.product_service.application.query.attr;

import com.example.product_service.application.dto.AttrDTO;
import com.example.product_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ListAttrsQuery implements Query<List<AttrDTO>> {
}
