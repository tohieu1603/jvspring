package com.example.catalog_service.application.command.variant;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.VariantAttr;
import com.example.catalog_service.domain.model.product.valueobject.*;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.domain.repository.VariantRepository;
import com.example.catalog_service.domain.service.ProductDomainService;
import com.example.catalog_service.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreateVariantHandler implements CommandHandler<CreateVariantCommand, Long> {

    private final ProductRepository productRepository;
    private final VariantRepository variantRepository;
    private final ProductDomainService productDomainService;

    @Override
    @Transactional
    public Long handle(CreateVariantCommand cmd) {
        log.info("Creating variant {} for product {}", cmd.getSku(), cmd.getProductId());

        // Verify product exists
        ProductId productId = ProductId.of(cmd.getProductId());
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(cmd.getProductId());
        }

        // Build variant
        Variant.VariantBuilder builder = Variant.builder()
            .productId(productId)
            .sku(Sku.of(cmd.getSku()))
            .price(Money.of(cmd.getPrice()))
            .cost(Money.of(cmd.getCost()))
            .salePrice(Money.of(cmd.getSalePrice()))
            .quantity(Quantity.of(cmd.getQty() != null ? cmd.getQty() : 0))
            .image(cmd.getImg())
            .weight(cmd.getWeight())
            .status(VariantStatus.ACTIVE);

        Variant variant = builder.build();

        // Validate pricing
        productDomainService.validateVariantPricing(variant);

        // Add attributes
        if (cmd.getAttrs() != null) {
            for (var attrCmd : cmd.getAttrs()) {
                variant.addAttr(VariantAttr.builder()
                    .attrId(attrCmd.getAttrId())
                    .valId(attrCmd.getValId())
                    .valText(attrCmd.getValText())
                    .build());
            }
        }

        // Save
        Variant saved = variantRepository.save(variant);
        return saved.getId().value();
    }
}
