package com.example.product_service.application.command.attr;

import com.example.product_service.application.command.CommandHandler;
import com.example.product_service.domain.model.attribute.valueobject.AttrId;
import com.example.product_service.domain.repository.AttrRepository;
import com.example.product_service.exception.AttrNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteAttrHandler implements CommandHandler<DeleteAttrCommand, Void> {

    private final AttrRepository attrRepository;

    @Override
    @Transactional
    public Void handle(DeleteAttrCommand cmd) {
        log.info("Deleting attribute: {}", cmd.getAttrId());

        AttrId attrId = AttrId.of(cmd.getAttrId());

        if (!attrRepository.existsById(attrId)) {
            throw new AttrNotFoundException(cmd.getAttrId());
        }

        attrRepository.delete(attrId);
        return null;
    }
}
