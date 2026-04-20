package com.example.shipping_service.controller;

import com.example.shipping_service.service.ShipmentApplicationService;
import com.example.shipping_service.dto.AssignTrackingRequest;
import com.example.shipping_service.dto.CreateShipmentRequest;
import com.example.shipping_service.dto.SetEstimatedDeliveryRequest;
import com.example.shipping_service.dto.ShipmentDTO;
import com.example.shipping_service.dto.TrackingInfoDTO;
import com.example.shipping_service.dto.UpdateStatusRequest;
import com.microservices.common.dto.ApiResponse;
import com.microservices.common.dto.PageResponse;
import com.microservices.common.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentApplicationService shipmentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentDTO>> createShipment(
            @Valid @RequestBody CreateShipmentRequest request) {
        ShipmentDTO dto = shipmentService.createShipment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shipment created", dto));
    }

    /**
     * Internal (service-to-service) endpoint — không check JWT role.
     * Dùng bởi payment-service khi payment PAID → auto-create shipment.
     * Production: nên thêm internal-API-key header.
     */
    @PostMapping("/internal")
    public ResponseEntity<ApiResponse<ShipmentDTO>> createShipmentInternal(
            @Valid @RequestBody CreateShipmentRequest request) {
        ShipmentDTO dto = shipmentService.createShipment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shipment created (internal)", dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShipmentDTO>> getShipment(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user) {
        ShipmentDTO dto = shipmentService.getShipmentForUser(id, user.getUserId(), user.hasRole("ADMIN"));
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<ShipmentDTO>> getShipmentByOrder(
            @PathVariable String orderId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        ShipmentDTO dto = shipmentService.getShipmentByOrderForUser(orderId, user.getUserId(), user.hasRole("ADMIN"));
        return ResponseEntity.ok(ApiResponse.success(dto));
    }

    @GetMapping("/tracking/{trackingNumber}")
    public ResponseEntity<ApiResponse<TrackingInfoDTO>> getShipmentByTracking(
            @PathVariable String trackingNumber) {
        return ResponseEntity.ok(ApiResponse.success(shipmentService.getTrackingInfo(trackingNumber)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<ShipmentDTO>>> getMyShipments(
            @AuthenticationPrincipal AuthenticatedUser user) {
        List<ShipmentDTO> result = shipmentService.getMyShipments(user.getUserId());
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentDTO>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {
        ShipmentDTO dto = shipmentService.updateStatus(id, request.getStatus(), request.getNotes());
        return ResponseEntity.ok(ApiResponse.success("Status updated", dto));
    }

    @PutMapping("/{id}/tracking")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentDTO>> assignTracking(
            @PathVariable Long id,
            @Valid @RequestBody AssignTrackingRequest request) {
        ShipmentDTO dto = shipmentService.assignTracking(id, request.getCarrier(), request.getTrackingNumber());
        return ResponseEntity.ok(ApiResponse.success("Tracking assigned", dto));
    }

    @PutMapping("/{id}/estimated-delivery")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentDTO>> setEstimatedDelivery(
            @PathVariable Long id,
            @Valid @RequestBody SetEstimatedDeliveryRequest request) {
        ShipmentDTO dto = shipmentService.setEstimatedDelivery(id, request.getEstimatedDeliveryDate());
        return ResponseEntity.ok(ApiResponse.success("Estimated delivery date set", dto));
    }

    @PostMapping("/{id}/delivered")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ShipmentDTO>> markDelivered(@PathVariable Long id) {
        ShipmentDTO dto = shipmentService.markDelivered(id);
        return ResponseEntity.ok(ApiResponse.success("Shipment marked as delivered", dto));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<ShipmentDTO>>> listByStatus(
            @PathVariable String status,
            @RequestParam(defaultValue = "0") int page,
            @Max(100) @RequestParam(defaultValue = "10") int size) {
        PageResponse<ShipmentDTO> result = shipmentService.listByStatus(status, page, size);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
