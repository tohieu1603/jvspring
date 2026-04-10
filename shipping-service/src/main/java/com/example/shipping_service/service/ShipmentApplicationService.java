package com.example.shipping_service.service;

import com.example.shipping_service.dto.CreateShipmentRequest;
import com.example.shipping_service.dto.ShipmentDTO;
import com.example.shipping_service.dto.TrackingInfoDTO;
import com.example.shipping_service.entity.Carrier;
import com.example.shipping_service.entity.ShipmentStatus;
import com.example.shipping_service.exception.DuplicateShipmentException;
import com.example.shipping_service.exception.InvalidShipmentStateException;
import com.example.shipping_service.exception.ShipmentAccessDeniedException;
import com.example.shipping_service.exception.ShipmentNotFoundException;
import com.example.shipping_service.entity.ShipmentJpaEntity;
import com.example.shipping_service.repository.ShipmentJpaRepository;
import com.microservices.common.dto.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class ShipmentApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentApplicationService.class);

    private final ShipmentJpaRepository shipmentRepository;

    public ShipmentApplicationService(ShipmentJpaRepository shipmentRepository) {
        this.shipmentRepository = shipmentRepository;
    }

    @Transactional
    public ShipmentDTO createShipment(CreateShipmentRequest req) {
        if (shipmentRepository.findByOrderId(req.getOrderId()).isPresent()) {
            throw new DuplicateShipmentException(req.getOrderId());
        }

        if (req.getCarrier() != null) {
            try {
                Carrier.valueOf(req.getCarrier());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid carrier: " + req.getCarrier());
            }
        }

        ShipmentJpaEntity entity = ShipmentJpaEntity.create(
                req.getOrderId(),
                req.getUserId(),
                ShipmentStatus.PENDING.name(),
                req.getRecipientName(),
                req.getRecipientPhone(),
                req.getAddressLine(),
                req.getCity()
        );

        if (req.getCarrier() != null) entity.setCarrier(req.getCarrier());
        if (req.getWard() != null) entity.setWard(req.getWard());
        if (req.getDistrict() != null) entity.setDistrict(req.getDistrict());
        if (req.getNotes() != null) entity.setNotes(req.getNotes());

        ShipmentJpaEntity saved = shipmentRepository.save(entity);
        log.debug("Created shipment {} for order {} userId {}", saved.getId(), req.getOrderId(), req.getUserId());
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public ShipmentDTO getShipment(Long id) {
        return toDTO(findById(id));
    }

    @Transactional(readOnly = true)
    public ShipmentDTO getShipmentForUser(Long id, Long userId, boolean isAdmin) {
        ShipmentJpaEntity entity = findById(id);
        if (!isAdmin && !entity.getUserId().equals(userId)) {
            throw new ShipmentAccessDeniedException(id);
        }
        return toDTO(entity);
    }

    @Transactional(readOnly = true)
    public ShipmentDTO getShipmentByOrder(String orderId) {
        return toDTO(shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ShipmentNotFoundException("order: " + orderId)));
    }

    @Transactional(readOnly = true)
    public ShipmentDTO getShipmentByTracking(String trackingNumber) {
        return toDTO(shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException("tracking: " + trackingNumber)));
    }

    @Transactional(readOnly = true)
    public TrackingInfoDTO getTrackingInfo(String trackingNumber) {
        ShipmentJpaEntity entity = shipmentRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ShipmentNotFoundException("Tracking not found: " + trackingNumber));
        return new TrackingInfoDTO(
                entity.getTrackingNumber(),
                entity.getCarrier(),
                entity.getStatus(),
                entity.getCity(),
                entity.getEstimatedDeliveryDate() != null ? entity.getEstimatedDeliveryDate().toString() : null,
                entity.getActualDeliveryDate() != null ? entity.getActualDeliveryDate().toString() : null
        );
    }

    @Transactional(readOnly = true)
    public ShipmentDTO getShipmentByOrderForUser(String orderId, Long userId, boolean isAdmin) {
        ShipmentJpaEntity entity = shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ShipmentNotFoundException("order: " + orderId));
        if (!isAdmin && !entity.getUserId().equals(userId)) {
            throw new ShipmentAccessDeniedException(entity.getId());
        }
        return toDTO(entity);
    }

    @Transactional(readOnly = true)
    public List<ShipmentDTO> getMyShipments(Long userId) {
        return shipmentRepository.findByUserId(userId).stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public ShipmentDTO updateStatus(Long id, String status, String notes) {
        try {
            ShipmentStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid shipment status: " + status);
        }

        ShipmentJpaEntity entity = findById(id);
        ShipmentStatus current = ShipmentStatus.valueOf(entity.getStatus());
        ShipmentStatus target = ShipmentStatus.valueOf(status);
        if (!current.canTransitionTo(target)) {
            throw new InvalidShipmentStateException(
                "Cannot transition from " + current + " to " + target);
        }
        entity.setStatus(status);
        if (notes != null) {
            entity.setNotes(notes);
        }
        ShipmentJpaEntity saved = shipmentRepository.save(entity);
        log.debug("Updated status of shipment {} to {}", id, status);
        return toDTO(saved);
    }

    @Transactional
    public ShipmentDTO assignTracking(Long id, String carrier, String trackingNumber) {
        try {
            Carrier.valueOf(carrier);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid carrier: " + carrier);
        }

        ShipmentJpaEntity entity = findById(id);

        // Prevent assigning tracking info to terminal-state shipments
        ShipmentStatus current = ShipmentStatus.valueOf(entity.getStatus());
        if (current == ShipmentStatus.DELIVERED || current == ShipmentStatus.RETURNED
                || current == ShipmentStatus.FAILED) {
            throw new IllegalStateException("Cannot modify shipment in " + current + " state");
        }

        // Reject duplicate tracking numbers already assigned to a different shipment
        shipmentRepository.findByTrackingNumber(trackingNumber).ifPresent(existing -> {
            if (!id.equals(existing.getId())) {
                throw new IllegalArgumentException(
                        "Tracking number " + trackingNumber + " is already used by shipment " + existing.getId());
            }
        });

        entity.setCarrier(carrier);
        entity.setTrackingNumber(trackingNumber);

        try {
            ShipmentJpaEntity saved = shipmentRepository.save(entity);
            log.debug("Assigned tracking {} ({}) to shipment {}", trackingNumber, carrier, id);
            return toDTO(saved);
        } catch (DataIntegrityViolationException ex) {
            // Race condition: another thread inserted the same tracking number concurrently
            throw new IllegalArgumentException(
                    "Tracking number " + trackingNumber + " is already in use (concurrent assignment)");
        }
    }

    @Transactional
    public ShipmentDTO setEstimatedDelivery(Long id, Instant estimatedDate) {
        ShipmentJpaEntity entity = findById(id);

        // Prevent updating estimated delivery on terminal-state shipments
        ShipmentStatus current = ShipmentStatus.valueOf(entity.getStatus());
        if (current == ShipmentStatus.DELIVERED || current == ShipmentStatus.RETURNED
                || current == ShipmentStatus.FAILED) {
            throw new IllegalStateException("Cannot modify shipment in " + current + " state");
        }

        entity.setEstimatedDeliveryDate(estimatedDate);
        ShipmentJpaEntity saved = shipmentRepository.save(entity);
        log.debug("Set estimated delivery of shipment {} to {}", id, estimatedDate);
        return toDTO(saved);
    }

    @Transactional
    public ShipmentDTO markDelivered(Long id) {
        ShipmentJpaEntity entity = findById(id);
        ShipmentStatus current = ShipmentStatus.valueOf(entity.getStatus());

        // Use canTransitionTo to validate the state machine allows this transition
        if (!current.canTransitionTo(ShipmentStatus.DELIVERED)) {
            throw new InvalidShipmentStateException(
                "Cannot mark as DELIVERED from state: " + current + ". Must be OUT_FOR_DELIVERY.");
        }

        Instant now = Instant.now();
        entity.setStatus(ShipmentStatus.DELIVERED.name());
        entity.setActualDeliveryDate(now);

        // Log a warning when actual delivery is significantly later than estimated (>1 day)
        // to support analytics without blocking delivery
        if (entity.getEstimatedDeliveryDate() != null) {
            Duration delay = Duration.between(entity.getEstimatedDeliveryDate(), now);
            if (delay.toHours() > 24) {
                log.warn("Shipment {} delivered {} hours late (estimated={}, actual={})",
                        id, delay.toHours(), entity.getEstimatedDeliveryDate(), now);
            }
        }

        ShipmentJpaEntity saved = shipmentRepository.save(entity);
        log.debug("Marked shipment {} as DELIVERED", id);
        return toDTO(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShipmentDTO> listByStatus(String status, int page, int size) {
        try {
            ShipmentStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid shipment status: " + status);
        }

        Page<ShipmentJpaEntity> pageResult = shipmentRepository.findByStatus(
                status, PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    // --- private helpers ---

    private ShipmentJpaEntity findById(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> new ShipmentNotFoundException(id));
    }

    private ShipmentDTO toDTO(ShipmentJpaEntity e) {
        return ShipmentDTO.builder()
                .id(e.getId())
                .orderId(e.getOrderId())
                .userId(e.getUserId())
                .carrier(e.getCarrier())
                .trackingNumber(e.getTrackingNumber())
                .status(e.getStatus())
                .recipientName(e.getRecipientName())
                .recipientPhone(e.getRecipientPhone())
                .addressLine(e.getAddressLine())
                .ward(e.getWard())
                .district(e.getDistrict())
                .city(e.getCity())
                .country(e.getCountry())
                .estimatedDeliveryDate(e.getEstimatedDeliveryDate())
                .actualDeliveryDate(e.getActualDeliveryDate())
                .notes(e.getNotes())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .version(e.getVersion())
                .build();
    }

    private PageResponse<ShipmentDTO> toPageResponse(Page<ShipmentJpaEntity> page) {
        List<ShipmentDTO> content = page.getContent().stream().map(this::toDTO).toList();
        return PageResponse.<ShipmentDTO>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .first(page.isFirst())
                .build();
    }
}
