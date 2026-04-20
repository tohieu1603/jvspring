package com.example.order_service.interfaces.rest.dto;

import com.example.order_service.domain.model.order.ReturnRequest.ReturnType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateReturnRequest {

    @NotBlank(message = "Reason is required")
    @Size(max = 500, message = "Reason must not exceed 500 characters")
    private String reason;

    @NotNull(message = "Return type is required")
    private ReturnType returnType;

    @DecimalMin(value = "0.0", inclusive = false, message = "Refund amount must be positive")
    private BigDecimal refundAmount;

    private List<String> images;
}
