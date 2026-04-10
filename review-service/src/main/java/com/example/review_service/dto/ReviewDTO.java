package com.example.review_service.dto;

import java.time.Instant;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewDTO {
    private Long id;
    private String productId;
    private Long userId;
    private int rating;
    private String title;
    private String comment;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
}
