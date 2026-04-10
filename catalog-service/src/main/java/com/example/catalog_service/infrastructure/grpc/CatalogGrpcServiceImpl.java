package com.example.catalog_service.infrastructure.grpc;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.application.query.product.GetProductHandler;
import com.example.catalog_service.application.query.product.GetProductQuery;
import com.example.catalog_service.application.query.variant.GetVariantHandler;
import com.example.catalog_service.application.query.variant.GetVariantQuery;
import com.example.catalog_service.grpc.CatalogGrpcServiceGrpc;
import com.example.catalog_service.grpc.GetProductRequest;
import com.example.catalog_service.grpc.GetVariantRequest;
import com.example.catalog_service.grpc.ProductResponse;
import com.example.catalog_service.grpc.VariantAttr;
import com.example.catalog_service.grpc.VariantResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class CatalogGrpcServiceImpl extends CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase {

    private final GetVariantHandler getVariantHandler;
    private final GetProductHandler getProductHandler;

    @Override
    public void getVariant(GetVariantRequest request, StreamObserver<VariantResponse> responseObserver) {
        try {
            VariantDTO variant = getVariantHandler.handle(
                    GetVariantQuery.builder()
                            .variantId(request.getVariantId())
                            .build());

            String productName = "";
            try {
                ProductDTO product = getProductHandler.handle(
                        GetProductQuery.builder()
                                .productId(variant.getProdId())
                                .build());
                productName = product.getName() != null ? product.getName() : "";
            } catch (Exception e) {
                log.warn("Could not fetch product name for prodId={}: {}", variant.getProdId(), e.getMessage());
            }

            VariantResponse.Builder builder = VariantResponse.newBuilder()
                    .setId(variant.getId())
                    .setProductId(variant.getProdId())
                    .setProductName(productName)
                    .setSku(variant.getSku() != null ? variant.getSku() : "")
                    .setPrice(variant.getPrice() != null ? variant.getPrice().doubleValue() : 0.0)
                    .setSalePrice(variant.getSalePrice() != null ? variant.getSalePrice().doubleValue() : 0.0)
                    .setQty(variant.getQty())
                    .setImg(variant.getImg() != null ? variant.getImg() : "")
                    .setStatus(variant.getStatus() != null ? variant.getStatus() : "");

            if (variant.getAttrs() != null) {
                variant.getAttrs().forEach(attr -> builder.addAttrs(
                        VariantAttr.newBuilder()
                                .setAttrName(attr.getAttrName() != null ? attr.getAttrName() : "")
                                .setVal(attr.getVal() != null ? attr.getVal() : "")
                                .build()));
            }

            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("GetVariant failed for variantId={}: {}", request.getVariantId(), e.getMessage());
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Variant not found: " + request.getVariantId())
                    .withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void getProduct(GetProductRequest request, StreamObserver<ProductResponse> responseObserver) {
        try {
            ProductDTO product = getProductHandler.handle(
                    GetProductQuery.builder()
                            .productId(request.getProductId())
                            .build());

            ProductResponse response = ProductResponse.newBuilder()
                    .setId(product.getId())
                    .setName(product.getName() != null ? product.getName() : "")
                    .setStatus(product.getStatus() != null ? product.getStatus() : "")
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("GetProduct failed for productId={}: {}", request.getProductId(), e.getMessage());
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Product not found: " + request.getProductId())
                    .withCause(e)
                    .asRuntimeException());
        }
    }
}
