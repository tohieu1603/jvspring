package com.example.search_service.service;

import java.time.Instant;
import java.util.List;
import java.util.stream.StreamSupport;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.example.search_service.dto.IndexProductRequest;
import com.example.search_service.dto.SearchRequest;
import com.example.search_service.entity.ProductDocument;
import com.example.search_service.repository.ProductSearchRepository;
import com.microservices.common.dto.PageResponse;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.MultiMatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.PrefixQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.TermQuery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchApplicationService {

    private static final String FIELD_NAME = "name";
    private static final String FIELD_DESCRIPTION = "description";
    private static final String FIELD_CATEGORY_NAME = "categoryName";
    private static final String FIELD_BRAND = "brand";
    private static final String FIELD_CATEGORY_ID = "categoryId";
    private static final String FIELD_STATUS = "status";
    private static final String FIELD_MIN_PRICE = "minPrice";
    private static final String FIELD_CREATED_AT = "createdAt";

    private final ProductSearchRepository productSearchRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    /**
     * Create or update a product in the Elasticsearch index.
     */
    public ProductDocument indexProduct(IndexProductRequest request) {
        log.debug("Indexing product id={}", request.getId());

        ProductDocument doc = ProductDocument.builder()
                .id(request.getId())
                .name(request.getName())
                .description(request.getDescription())
                .categoryId(request.getCategoryId())
                .categoryName(request.getCategoryName())
                .brand(request.getBrand())
                .status(request.getStatus() != null ? request.getStatus() : "ACTIVE")
                .minPrice(request.getMinPrice())
                .maxPrice(request.getMaxPrice())
                .totalStock(request.getTotalStock())
                .tags(request.getTags())
                .createdAt(request.getCreatedAt() != null ? request.getCreatedAt() : Instant.now())
                .updatedAt(Instant.now())
                .build();

        ProductDocument saved = productSearchRepository.save(doc);
        log.debug("Product indexed successfully id={}", saved.getId());
        return saved;
    }

    /**
     * Remove a product from the index.
     * @Async so HTTP admin DELETE /api/search/index/{id} returns immediately.
     */
    @Async
    public void removeProduct(String productId) {
        log.debug("Removing product from index id={}", productId);
        productSearchRepository.deleteById(productId);
    }

    /**
     * Full-text search with optional filters and sort.
     */
    public PageResponse<ProductDocument> searchProducts(SearchRequest request) {
        log.debug("Searching products query='{}' page={} size={}", request.getQuery(), request.getPage(), request.getSize());

        BoolQuery.Builder boolQuery = new BoolQuery.Builder();

        // must: multi_match on name + description + categoryName + brand
        if (request.getQuery() != null && !request.getQuery().isBlank()) {
            boolQuery.must(MultiMatchQuery.of(m -> m
                    .fields(FIELD_NAME + "^3", FIELD_DESCRIPTION, FIELD_CATEGORY_NAME, FIELD_BRAND)
                    .query(request.getQuery())
                    .fuzziness("AUTO")
            )._toQuery());
        }

        // filter: status
        String status = request.getStatus() != null ? request.getStatus() : "ACTIVE";
        boolQuery.filter(TermQuery.of(t -> t.field(FIELD_STATUS).value(status))._toQuery());

        // filter: categoryId
        if (request.getCategoryId() != null && !request.getCategoryId().isBlank()) {
            boolQuery.filter(TermQuery.of(t -> t.field(FIELD_CATEGORY_ID).value(request.getCategoryId()))._toQuery());
        }

        // filter: brand
        if (request.getBrand() != null && !request.getBrand().isBlank()) {
            boolQuery.filter(TermQuery.of(t -> t.field(FIELD_BRAND).value(request.getBrand()))._toQuery());
        }

        // filter: price range (NumberRangeQuery API)
        if (request.getMinPrice() != null || request.getMaxPrice() != null) {
            boolQuery.filter(RangeQuery.of(r -> {
                var nrq = r.number(n -> {
                    var b = n.field(FIELD_MIN_PRICE);
                    if (request.getMinPrice() != null) b.gte(request.getMinPrice().doubleValue());
                    if (request.getMaxPrice() != null) b.lte(request.getMaxPrice().doubleValue());
                    return b;
                });
                return nrq;
            })._toQuery());
        }

        // build sort
        Sort sort = buildSort(request.getSortBy());

        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(Query.of(q -> q.bool(boolQuery.build())))
                .withPageable(PageRequest.of(request.getPage(), request.getSize(), sort))
                .build();

        SearchHits<ProductDocument> searchHits = elasticsearchOperations.search(nativeQuery, ProductDocument.class);

        List<ProductDocument> content = searchHits.getSearchHits().stream()
                .map(SearchHit::getContent)
                .collect(java.util.stream.Collectors.toList());

        long totalElements = searchHits.getTotalHits();
        int totalPages = (int) Math.ceil((double) totalElements / request.getSize());

        return PageResponse.<ProductDocument>builder()
                .content(content)
                .pageNumber(request.getPage())
                .pageSize(request.getSize())
                .totalElements(totalElements)
                .totalPages(totalPages)
                .first(request.getPage() == 0)
                .last(request.getPage() >= totalPages - 1)
                .build();
    }

    /**
     * Autocomplete suggestions — prefix search on product names.
     */
    public List<String> getSuggestions(String query, int size) {
        log.debug("Getting suggestions for query='{}' size={}", query, size);

        if (query == null || query.isBlank()) {
            return List.of();
        }

        NativeQuery nativeQuery = NativeQuery.builder()
                .withQuery(Query.of(q -> q.prefix(
                        PrefixQuery.of(p -> p.field(FIELD_NAME).value(query.toLowerCase()))
                )))
                .withPageable(PageRequest.of(0, size))
                .build();

        SearchHits<ProductDocument> searchHits = elasticsearchOperations.search(nativeQuery, ProductDocument.class);

        return searchHits.getSearchHits().stream()
                .map(hit -> hit.getContent().getName())
                .distinct()
                .limit(size)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Bulk index — index all provided products, return count indexed.
     */
    public int reindexAll(List<IndexProductRequest> requests) {
        log.debug("Bulk indexing {} products", requests.size());

        List<ProductDocument> docs = requests.stream()
                .map(req -> ProductDocument.builder()
                        .id(req.getId())
                        .name(req.getName())
                        .description(req.getDescription())
                        .categoryId(req.getCategoryId())
                        .categoryName(req.getCategoryName())
                        .brand(req.getBrand())
                        .status(req.getStatus() != null ? req.getStatus() : "ACTIVE")
                        .minPrice(req.getMinPrice())
                        .maxPrice(req.getMaxPrice())
                        .totalStock(req.getTotalStock())
                        .tags(req.getTags())
                        .createdAt(req.getCreatedAt() != null ? req.getCreatedAt() : Instant.now())
                        .updatedAt(Instant.now())
                        .build())
                .collect(java.util.stream.Collectors.toList());

        Iterable<ProductDocument> saved = productSearchRepository.saveAll(docs);
        int count = (int) StreamSupport.stream(saved.spliterator(), false).count();
        log.debug("Bulk indexing complete, indexed={}", count);
        return count;
    }

    private Sort buildSort(String sortBy) {
        if (sortBy == null) {
            return Sort.unsorted();
        }
        return switch (sortBy) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, FIELD_MIN_PRICE);
            case "price_desc" -> Sort.by(Sort.Direction.DESC, FIELD_MIN_PRICE);
            case "newest" -> Sort.by(Sort.Direction.DESC, FIELD_CREATED_AT);
            default -> Sort.unsorted(); // "relevance" — ES _score ordering
        };
    }
}
