package com.example.category_service.infrastructure.grpc;

import com.example.category_service.domain.model.category.Category;
import com.example.category_service.domain.model.category.valueobject.CategoryId;
import com.example.category_service.domain.repository.CategoryRepository;
import com.example.category_service.grpc.*;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;
import java.util.Optional;

/**
 * gRPC service implementation for category inter-service communication.
 */
@GrpcService
@RequiredArgsConstructor
@Slf4j
public class CategoryGrpcServiceImpl extends CategoryGrpcServiceGrpc.CategoryGrpcServiceImplBase {

    private final CategoryRepository categoryRepository;

    @Override
    public void getById(GetCategoryRequest request, StreamObserver<CategoryResponse> responseObserver) {
        log.debug("gRPC: GetById called for id={}", request.getId());

        Optional<Category> categoryOpt = categoryRepository.findById(CategoryId.of(request.getId()));

        CategoryResponse.Builder responseBuilder = CategoryResponse.newBuilder();

        if (categoryOpt.isPresent()) {
            Category category = categoryOpt.get();
            responseBuilder.setFound(true);
            responseBuilder.setCategory(toCategoryData(category));
        } else {
            responseBuilder.setFound(false);
        }

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void existsAndActive(GetCategoryRequest request, StreamObserver<ExistsResponse> responseObserver) {
        log.debug("gRPC: ExistsAndActive called for id={}", request.getId());

        Optional<Category> categoryOpt = categoryRepository.findById(CategoryId.of(request.getId()));

        ExistsResponse.Builder responseBuilder = ExistsResponse.newBuilder();

        if (categoryOpt.isPresent()) {
            Category category = categoryOpt.get();
            responseBuilder.setExists(true);
            responseBuilder.setActive(category.isActive());
        } else {
            responseBuilder.setExists(false);
            responseBuilder.setActive(false);
        }

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void getByIds(GetCategoriesRequest request, StreamObserver<CategoriesResponse> responseObserver) {
        log.debug("gRPC: GetByIds called for ids={}", request.getIdsList());

        List<CategoryId> categoryIds = request.getIdsList().stream()
            .map(CategoryId::of)
            .toList();

        List<Category> categories = categoryRepository.findByIds(categoryIds);

        CategoriesResponse.Builder responseBuilder = CategoriesResponse.newBuilder();
        for (Category category : categories) {
            responseBuilder.addCategories(toCategoryData(category));
        }

        responseObserver.onNext(responseBuilder.build());
        responseObserver.onCompleted();
    }

    private CategoryData toCategoryData(Category category) {
        CategoryData.Builder builder = CategoryData.newBuilder()
            .setId(category.getId().getValue())
            .setName(category.getName().getValue())
            .setActive(category.isActive())
            .setSortOrder(category.getSortOrder());

        if (category.getDescription() != null) {
            builder.setDescription(category.getDescription().getValue());
        }
        if (category.getParentId() != null) {
            builder.setParentId(category.getParentId().getValue());
        }
        // Note: slug might not exist in current domain model, adding placeholder
        builder.setSlug(category.getName().getValue().toLowerCase().replace(" ", "-"));

        return builder.build();
    }
}
