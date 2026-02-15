package com.example.product_service.infrastructure.client;

import com.example.product_service.grpc.*;
import com.example.product_service.infrastructure.client.dto.CategoryClientDTO;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * gRPC client for category-service communication.
 * Replaces REST-based CategoryServiceClient.
 */
@Component
@Slf4j
public class CategoryGrpcClient implements CategoryServiceClient {

    @GrpcClient("category-service")
    private CategoryGrpcServiceGrpc.CategoryGrpcServiceBlockingStub categoryStub;

    @Override
    public Optional<CategoryClientDTO> getById(Long id, String authToken) {
        log.debug("gRPC: Getting category by id={}", id);

        try {
            GetCategoryRequest request = GetCategoryRequest.newBuilder()
                .setId(id)
                .build();

            CategoryResponse response = categoryStub.getById(request);

            if (response.getFound()) {
                CategoryData data = response.getCategory();
                return Optional.of(CategoryClientDTO.builder()
                    .id(data.getId())
                    .name(data.getName())
                    .slug(data.getSlug())
                    .parentId(data.getParentId() != 0 ? data.getParentId() : null)
                    .active(data.getActive())
                    .build());
            }

            return Optional.empty();

        } catch (StatusRuntimeException e) {
            log.error("gRPC error getting category {}: {}", id, e.getStatus());
            return Optional.empty();
        }
    }

    @Override
    public boolean existsAndActive(Long id, String authToken) {
        log.debug("gRPC: Checking category exists and active id={}", id);

        try {
            GetCategoryRequest request = GetCategoryRequest.newBuilder()
                .setId(id)
                .build();

            ExistsResponse response = categoryStub.existsAndActive(request);
            return response.getExists() && response.getActive();

        } catch (StatusRuntimeException e) {
            log.error("gRPC error checking category {}: {}", id, e.getStatus());
            // Graceful degradation: allow operation if category service is down
            return true;
        }
    }
}
