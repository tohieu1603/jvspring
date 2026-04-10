package com.example.catalog_service.application.query.attr;

import com.example.catalog_service.application.dto.AttrDTO;
import com.example.catalog_service.application.query.QueryHandler;
import com.example.catalog_service.domain.repository.AttrRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.AttrMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ListAttrsHandler implements QueryHandler<ListAttrsQuery, List<AttrDTO>> {

    private final AttrRepository attrRepository;
    private final AttrMapper attrMapper;

    @Override
    @Transactional(readOnly = true)
    public List<AttrDTO> handle(ListAttrsQuery query) {
        return attrRepository.findAll().stream()
            .map(attrMapper::toDTO)
            .toList();
    }
}
