package com.example.order_service.application.service;

import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.dto.OrderItemDTO;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.ReturnRequest;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderDtoMapper {

    private final ObjectMapper objectMapper;

    public OrderDTO toDTO(Order order) {
        List<OrderItemDTO> items = order.getItems().stream()
                .map(this::toItemDTO)
                .toList();

        ShippingAddress sa = order.getShippingAddress();

        return OrderDTO.builder()
                .id(order.getIdValue())
                .userId(order.getUserIdValue())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount().getValue())
                .shippingAddress(sa != null ? sa.toFullLine() : null)
                .notes(order.getNotes())
                .items(items)
                .createdAt(order.getCreatedAt())
                .completedAt(order.getCompletedAt())
                .failureReason(order.getFailureReason())
                .addressId(order.getAddressId() != null ? order.getAddressId().getValue() : null)
                .recipientName(order.getRecipientName() != null ? order.getRecipientName().getValue() : null)
                .recipientPhone(order.getRecipientPhone() != null ? order.getRecipientPhone().getValue() : null)
                .ward(sa != null ? sa.getWard() : null)
                .district(sa != null ? sa.getDistrict() : null)
                .city(sa != null ? sa.getCity() : null)
                .country(sa != null ? sa.getCountry() : null)
                .postalCode(sa != null ? sa.getPostalCode() : null)
                .build();
    }

    public OrderItemDTO toItemDTO(OrderItem item) {
        return OrderItemDTO.builder()
                .id(item.getId() != null ? item.getId().getValue() : null)
                .productId(item.getProductId().getValue())
                .productName(item.getProductName().getValue())
                .unitPrice(item.getUnitPrice().getValue())
                .quantity(item.getQuantity().getValue())
                .subtotal(item.getSubtotal().getValue())
                .build();
    }

    public ReturnRequestDTO toReturnDTO(ReturnRequest rr) {
        List<String> images = fromJson(rr.getImages());
        return ReturnRequestDTO.builder()
                .id(rr.getIdValue())
                .orderId(rr.getOrderIdValue())
                .userId(rr.getUserIdValue())
                .reason(rr.getReason() != null ? rr.getReason().getValue() : null)
                .returnType(rr.getReturnType())
                .status(rr.getStatus())
                .refundAmount(rr.getRefundAmount() != null ? rr.getRefundAmount().getValue() : null)
                .adminNote(rr.getAdminNote())
                .images(images)
                .createdAt(rr.getCreatedAt())
                .updatedAt(rr.getUpdatedAt())
                .build();
    }

    public String toJson(List<String> images) {
        if (images == null || images.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(images);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialise images list: {}", e.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public List<String> fromJson(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, List.class);
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialise images JSON: {}", e.getMessage());
            return List.of();
        }
    }
}
