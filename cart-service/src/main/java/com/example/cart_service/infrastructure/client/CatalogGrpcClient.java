package com.example.cart_service.infrastructure.client;

import com.example.cart_service.application.dto.CatalogVariantDTO;
import com.example.cart_service.exception.ProductNotFoundException;
import com.example.cart_service.exception.ServiceUnavailableException;
import com.example.catalog_service.grpc.CatalogGrpcServiceGrpc;
import com.example.catalog_service.grpc.GetVariantRequest;
import com.example.catalog_service.grpc.VariantAttr;
import com.example.catalog_service.grpc.VariantResponse;
import io.grpc.Channel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
@Slf4j
public class CatalogGrpcClient {

    private final CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stub;

    public CatalogGrpcClient(@GrpcClient("catalog-service") Channel channel) {
        this.stub = CatalogGrpcServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Fetch variant details from catalog-service via gRPC.
     *
     * @throws ProductNotFoundException    if variant not found (NOT_FOUND status)
     * @throws ServiceUnavailableException if catalog-service is unreachable
     */
    public CatalogVariantDTO getVariant(Long variantId) {
        log.info("gRPC getVariant request for variantId={}", variantId);
        try {
            VariantResponse response = stub.getVariant(
                    GetVariantRequest.newBuilder().setVariantId(variantId).build());
            return mapToDTO(response);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                log.warn("Variant {} not found in catalog-service", variantId);
                throw new ProductNotFoundException(variantId);
            }
            log.error("gRPC getVariant failed for variantId={}: {} - {}", variantId,
                    e.getStatus().getCode(), e.getMessage());
            throw new ServiceUnavailableException("Catalog service unavailable");
        }
    }

    /**
     * Try to fetch variant — returns empty Optional on service failure (graceful degradation).
     * Returns Optional with inactive DTO when variant is NOT_FOUND.
     * Same pattern as old ProductServiceClient.tryGetProduct.
     */
    public Optional<CatalogVariantDTO> tryGetVariant(Long variantId) {
        try {
            return Optional.of(getVariant(variantId));
        } catch (ServiceUnavailableException e) {
            log.warn("Catalog service unavailable while re-validating variant {}: {}", variantId, e.getMessage());
            return Optional.empty();
        } catch (ProductNotFoundException e) {
            // Variant definitively gone — return synthetic inactive DTO
            return Optional.of(CatalogVariantDTO.builder()
                    .variantId(variantId)
                    .status("INACTIVE")
                    .build());
        }
    }

    private CatalogVariantDTO mapToDTO(VariantResponse r) {
        Map<String, String> attrs = new HashMap<>();
        for (VariantAttr attr : r.getAttrsList()) {
            attrs.put(attr.getAttrName(), attr.getVal());
        }
        return CatalogVariantDTO.builder()
                .variantId(r.getId())
                .productId(r.getProductId())
                .productName(r.getProductName())
                .sku(r.getSku())
                .price(BigDecimal.valueOf(r.getPrice()))
                .salePrice(r.getSalePrice() > 0 ? BigDecimal.valueOf(r.getSalePrice()) : null)
                .qty(r.getQty())
                .img(r.getImg())
                .status(r.getStatus())
                .attrs(attrs)
                .build();
    }
}
