package com.example.search_service.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import com.example.search_service.application.dto.IndexProductRequest;
import com.example.search_service.application.dto.SearchRequest;
import com.example.search_service.domain.document.ProductDocument;
import com.example.search_service.domain.repository.ProductSearchRepository;
import com.microservices.common.dto.PageResponse;

@ExtendWith(MockitoExtension.class)
class SearchApplicationServiceTest {

    @Mock
    private ProductSearchRepository productSearchRepository;

    @Mock
    private ElasticsearchOperations elasticsearchOperations;

    @InjectMocks
    private SearchApplicationService searchApplicationService;

    private ProductDocument sampleDoc;
    private IndexProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleDoc = ProductDocument.builder()
                .id("prod-001")
                .name("Test Product")
                .description("A great product")
                .categoryId("cat-1")
                .categoryName("Electronics")
                .brand("TestBrand")
                .status("ACTIVE")
                .minPrice(10.0)
                .maxPrice(50.0)
                .totalStock(100)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        sampleRequest = IndexProductRequest.builder()
                .id("prod-001")
                .name("Test Product")
                .description("A great product")
                .categoryId("cat-1")
                .categoryName("Electronics")
                .brand("TestBrand")
                .status("ACTIVE")
                .minPrice(10.0)
                .maxPrice(50.0)
                .totalStock(100)
                .build();
    }

    @Test
    void indexProduct_savesAndReturnsDocument() {
        when(productSearchRepository.save(any(ProductDocument.class))).thenReturn(sampleDoc);

        ProductDocument result = searchApplicationService.indexProduct(sampleRequest);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("prod-001");
        assertThat(result.getName()).isEqualTo("Test Product");
        verify(productSearchRepository).save(any(ProductDocument.class));
    }

    @Test
    void removeProduct_deletesById() {
        searchApplicationService.removeProduct("prod-001");
        verify(productSearchRepository).deleteById("prod-001");
    }

    @Test
    void reindexAll_returnsCount() {
        List<IndexProductRequest> requests = List.of(sampleRequest, sampleRequest);
        List<ProductDocument> docs = List.of(sampleDoc, sampleDoc);
        when(productSearchRepository.saveAll(any())).thenReturn(docs);

        int count = searchApplicationService.reindexAll(requests);

        assertThat(count).isEqualTo(2);
        verify(productSearchRepository).saveAll(any());
    }

    @Test
    void getSuggestions_emptyQuery_returnsEmptyList() {
        List<String> suggestions = searchApplicationService.getSuggestions("", 5);
        assertThat(suggestions).isEmpty();
    }

    @Test
    void getSuggestions_nullQuery_returnsEmptyList() {
        List<String> suggestions = searchApplicationService.getSuggestions(null, 5);
        assertThat(suggestions).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchProducts_returnsPageResponse() {
        SearchHits<ProductDocument> mockHits = org.mockito.Mockito.mock(SearchHits.class);
        when(mockHits.getTotalHits()).thenReturn(1L);
        SearchHit<ProductDocument> mockHit = org.mockito.Mockito.mock(SearchHit.class);
        when(mockHit.getContent()).thenReturn(sampleDoc);
        when(mockHits.getSearchHits()).thenReturn(List.of(mockHit));
        // Use NativeQuery.class to resolve the overload ambiguity between
        // SearchOperations.search(Query, Class) and search(MoreLikeThisQuery, Class)
        when(elasticsearchOperations.search(any(NativeQuery.class), eq(ProductDocument.class)))
                .thenReturn(mockHits);

        SearchRequest request = SearchRequest.builder()
                .query("test")
                .page(0)
                .size(20)
                .sortBy("relevance")
                .build();

        PageResponse<ProductDocument> result = searchApplicationService.searchProducts(request);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getPageNumber()).isEqualTo(0);
        assertThat(result.getPageSize()).isEqualTo(20);
    }
}
