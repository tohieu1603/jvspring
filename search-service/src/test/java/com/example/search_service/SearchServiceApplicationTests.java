package com.example.search_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.test.context.ActiveProfiles;

import com.example.search_service.domain.repository.ProductSearchRepository;

/**
 * Context load test only.
 * Elasticsearch requires a running instance, so repository/operations are mocked.
 */
@SpringBootTest
@ActiveProfiles("test")
class SearchServiceApplicationTests {

    @MockBean
    private ProductSearchRepository productSearchRepository;

    @MockBean
    private ElasticsearchOperations elasticsearchOperations;

    @Test
    void contextLoads() {
        // Verifies Spring context starts successfully
    }
}
