package com.example.review_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReviewRequest {

    @NotBlank
    private String productId;

    @NotNull
    @Min(1)
    @Max(5)
    private Integer rating;

    /** Optional title: 3–200 characters when provided. */
    @Size(min = 3, max = 200, message = "Title must be between 3 and 200 characters")
    private String title;

    /** Optional comment: 10–2000 characters when provided. */
    @Size(min = 10, max = 2000, message = "Comment must be between 10 and 2000 characters")
    private String comment;
}
