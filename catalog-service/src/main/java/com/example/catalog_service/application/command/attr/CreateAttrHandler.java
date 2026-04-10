package com.example.catalog_service.application.command.attr;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.model.attribute.Attr;
import com.example.catalog_service.domain.model.attribute.AttrVal;
import com.example.catalog_service.domain.model.attribute.valueobject.AttrType;
import com.example.catalog_service.domain.repository.AttrRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreateAttrHandler implements CommandHandler<CreateAttrCommand, Long> {

    private final AttrRepository attrRepository;

    @Override
    @Transactional
    public Long handle(CreateAttrCommand cmd) {
        log.info("Creating attribute: {}", cmd.getCode());

        // Check unique code
        if (attrRepository.existsByCode(cmd.getCode())) {
            throw new IllegalArgumentException("Attribute with code already exists: " + cmd.getCode());
        }

        // Create attribute
        Attr attr = Attr.create(
            cmd.getCode(),
            cmd.getName(),
            AttrType.fromString(cmd.getType())
        );

        // Add values
        if (cmd.getValues() != null) {
            for (var valCmd : cmd.getValues()) {
                attr.addValue(AttrVal.create(null, valCmd.getVal(), valCmd.getCode()));
            }
        }

        // Save
        Attr saved = attrRepository.save(attr);
        return saved.getId().value();
    }
}
