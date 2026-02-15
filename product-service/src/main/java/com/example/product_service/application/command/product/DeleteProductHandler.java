package com.example.product_service.application.command.product;

import com.example.product_service.application.command.CommandHandler;
import com.example.product_service.domain.model.product.valueobject.ProductId;
import com.example.product_service.domain.repository.ProductRepository;
import com.example.product_service.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteProductHandler implements CommandHandler<DeleteProductCommand, Void> {

    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Void handle(DeleteProductCommand cmd) {
        log.info("Deleting product: {}", cmd.getProductId());

        ProductId productId = ProductId.of(cmd.getProductId());

        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(cmd.getProductId());
        }

        productRepository.delete(productId);
        return null;
    }
}
