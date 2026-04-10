package com.example.catalog_service.application.command.attr;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.model.attribute.Attr;
import com.example.catalog_service.domain.model.attribute.AttrVal;
import com.example.catalog_service.domain.model.attribute.valueobject.AttrId;
import com.example.catalog_service.domain.repository.AttrRepository;
import com.example.catalog_service.exception.AttrNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AddAttrValueHandler implements CommandHandler<AddAttrValueCommand, Void> {

    private final AttrRepository attrRepository;

    @Override
    @Transactional
    public Void handle(AddAttrValueCommand cmd) {
        log.info("Adding value '{}' to attribute {}", cmd.getVal(), cmd.getAttrId());

        Attr attr = attrRepository.findById(AttrId.of(cmd.getAttrId()))
            .orElseThrow(() -> new AttrNotFoundException(cmd.getAttrId()));

        attr.addValue(AttrVal.create(cmd.getAttrId(), cmd.getVal(), cmd.getCode()));
        attrRepository.save(attr);

        return null;
    }
}
