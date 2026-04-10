package com.example.catalog_service.application.query.attr;

import com.example.catalog_service.application.dto.AttrDTO;
import com.example.catalog_service.application.query.QueryHandler;
import com.example.catalog_service.domain.model.attribute.Attr;
import com.example.catalog_service.domain.model.attribute.valueobject.AttrId;
import com.example.catalog_service.domain.repository.AttrRepository;
import com.example.catalog_service.exception.AttrNotFoundException;
import com.example.catalog_service.infrastructure.persistence.mapper.AttrMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetAttrHandler implements QueryHandler<GetAttrQuery, AttrDTO> {

    private final AttrRepository attrRepository;
    private final AttrMapper attrMapper;

    @Override
    @Transactional(readOnly = true)
    public AttrDTO handle(GetAttrQuery query) {
        Attr attr;

        if (query.getAttrId() != null) {
            attr = attrRepository.findById(AttrId.of(query.getAttrId()))
                .orElseThrow(() -> new AttrNotFoundException(query.getAttrId()));
        } else if (query.getCode() != null) {
            attr = attrRepository.findByCode(query.getCode())
                .orElseThrow(() -> new AttrNotFoundException("code: " + query.getCode()));
        } else {
            throw new IllegalArgumentException("Either attrId or code must be provided");
        }

        return attrMapper.toDTO(attr);
    }
}
