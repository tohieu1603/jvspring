package com.example.catalog_service.infrastructure.ai;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * AI-powered SEO content generator for products.
 * Uses BytePlus Kimi K2.5 to auto-generate meta title, description, keywords.
 * Falls back to simple rule-based generation if AI is unavailable.
 */
@Component
@Slf4j
public class SeoGenerator {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${openai.api-key:}")
    private String apiKey;

    @Value("${openai.model:kimi-k2.5}")
    private String model;

    @Value("${openai.base-url:https://ark.ap-southeast.bytepluses.com/api/v3}")
    private String baseUrl;

    private static final String SEO_PROMPT = """
            Bạn là chuyên gia SEO cho sàn thương mại điện tử Việt Nam.
            Tạo nội dung SEO cho sản phẩm dựa trên thông tin được cung cấp.
            Trả về JSON duy nhất, không giải thích:
            {
              "metaTitle": "<tối đa 60 ký tự, chứa từ khóa chính, hấp dẫn>",
              "metaDescription": "<tối đa 155 ký tự, mô tả ngắn gọn, kêu gọi hành động>",
              "metaKeywords": "<5-8 từ khóa phân cách bằng dấu phẩy, tiếng Việt>"
            }
            Quy tắc:
            - metaTitle: Tên sản phẩm + đặc điểm nổi bật + thương hiệu
            - metaDescription: Mô tả ngắn + giá trị + kêu gọi "Mua ngay"
            - metaKeywords: Từ khóa chính, đồng nghĩa, thương hiệu, danh mục
            """;

    public SeoGenerator(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Generate SEO content for a product using AI.
     * Falls back to rule-based generation if AI fails.
     */
    public SeoContent generate(String productName, String description, String brand, String categoryName) {
        if (apiKey == null || apiKey.isBlank()) {
            log.debug("No AI API key configured, using rule-based SEO");
            return fallbackGenerate(productName, description, brand);
        }

        try {
            String userMessage = String.format(
                    "Sản phẩm: %s\nMô tả: %s\nThương hiệu: %s\nDanh mục: %s",
                    productName,
                    description != null ? description : "Không có",
                    brand != null ? brand : "Không có",
                    categoryName != null ? categoryName : "Không có"
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", SEO_PROMPT),
                            Map.of("role", "user", "content", userMessage)
                    ),
                    "temperature", 0.3,
                    "max_tokens", 300
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                    baseUrl + "/chat/completions",
                    new HttpEntity<>(body, headers),
                    Map.class
            );

            if (response == null) return fallbackGenerate(productName, description, brand);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) return fallbackGenerate(productName, description, brand);

            @SuppressWarnings("unchecked")
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
            String content = (String) message.get("content");

            SeoContent seo = objectMapper.readValue(content.trim(), SeoContent.class);
            log.info("AI SEO generated for '{}': title='{}' ({} chars)",
                    productName, seo.metaTitle, seo.metaTitle != null ? seo.metaTitle.length() : 0);
            return seo;

        } catch (Exception e) {
            log.warn("AI SEO generation failed for '{}': {}", productName, e.getMessage());
            return fallbackGenerate(productName, description, brand);
        }
    }

    /**
     * Rule-based fallback SEO generation (no AI needed).
     */
    private SeoContent fallbackGenerate(String name, String description, String brand) {
        SeoContent seo = new SeoContent();

        // Meta Title: "Tên sản phẩm - Thương hiệu | Mua ngay" (max 60 chars)
        String titleBase = brand != null ? name + " - " + brand : name;
        seo.metaTitle = titleBase.length() > 50 ? titleBase.substring(0, 50) + " | Mua ngay" : titleBase + " | Mua ngay";
        if (seo.metaTitle.length() > 70) seo.metaTitle = seo.metaTitle.substring(0, 70);

        // Meta Description (max 155 chars)
        if (description != null && !description.isBlank()) {
            seo.metaDescription = description.length() > 130
                    ? description.substring(0, 130) + "... Mua ngay!"
                    : description + " Mua ngay với giá tốt nhất!";
        } else {
            seo.metaDescription = "Mua " + name + " chính hãng giá tốt. Giao hàng nhanh, đổi trả miễn phí.";
        }
        if (seo.metaDescription.length() > 160) seo.metaDescription = seo.metaDescription.substring(0, 160);

        // Meta Keywords
        StringBuilder kw = new StringBuilder(name.toLowerCase());
        if (brand != null) kw.append(", ").append(brand.toLowerCase());
        kw.append(", mua ").append(name.toLowerCase());
        kw.append(", giá ").append(name.toLowerCase());
        seo.metaKeywords = kw.toString();
        if (seo.metaKeywords.length() > 300) seo.metaKeywords = seo.metaKeywords.substring(0, 300);

        return seo;
    }

    /**
     * SEO content DTO.
     */
    public static class SeoContent {
        public String metaTitle;
        public String metaDescription;
        public String metaKeywords;
    }
}
