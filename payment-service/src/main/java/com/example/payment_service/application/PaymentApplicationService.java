package com.example.payment_service.application;

import com.example.payment_service.application.dto.ConfirmPaymentRequest;
import com.example.payment_service.application.dto.InitiatePaymentRequest;
import com.example.payment_service.application.dto.PaymentDTO;
import com.example.payment_service.application.dto.RefundRequest;
import com.example.payment_service.domain.PaymentMethod;
import com.example.payment_service.domain.PaymentStatus;
import com.example.payment_service.exception.DuplicatePaymentException;
import com.example.payment_service.exception.InvalidPaymentStateException;
import com.example.payment_service.exception.PaymentNotFoundException;
import com.example.payment_service.exception.PaymentAccessDeniedException;
import com.example.payment_service.infrastructure.event.PaymentCompletedEvent;
import com.example.payment_service.infrastructure.event.PaymentEventPublisher;
import com.example.payment_service.infrastructure.persistence.PaymentJpaEntity;
import com.example.payment_service.infrastructure.persistence.PaymentJpaRepository;
import com.example.payment_service.infrastructure.momo.MomoPayUrlService;
import com.example.payment_service.infrastructure.order.OrderServiceClient;
import com.example.payment_service.infrastructure.sepay.SepayQrService;
import com.example.payment_service.infrastructure.shipping.ShippingServiceClient;
import com.microservices.common.dto.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class PaymentApplicationService {

    private static final Logger log = LoggerFactory.getLogger(PaymentApplicationService.class);

    private final PaymentJpaRepository paymentRepository;
    private final PaymentEventPublisher eventPublisher;
    private final SepayQrService sepayQrService;
    private final MomoPayUrlService momoPayUrlService;
    private final ShippingServiceClient shippingServiceClient;
    private final OrderServiceClient orderServiceClient;

    public PaymentApplicationService(PaymentJpaRepository paymentRepository,
                                      PaymentEventPublisher eventPublisher,
                                      SepayQrService sepayQrService,
                                      MomoPayUrlService momoPayUrlService,
                                      ShippingServiceClient shippingServiceClient,
                                      OrderServiceClient orderServiceClient) {
        this.paymentRepository = paymentRepository;
        this.eventPublisher = eventPublisher;
        this.sepayQrService = sepayQrService;
        this.momoPayUrlService = momoPayUrlService;
        this.shippingServiceClient = shippingServiceClient;
        this.orderServiceClient = orderServiceClient;
    }

    /**
     * Initiates a new payment.
     *
     * Race-condition safety: acquires a pessimistic write lock on the orderId row
     * before checking for duplicates, so two concurrent requests for the same order
     * cannot both pass the guard and create two payments.  The DB unique constraint
     * on orderId provides a final safety net.
     *
     * Idempotency: if the caller supplies an idempotencyKey and a payment with that
     * key already exists, the existing payment is returned unchanged.
     */
    @Transactional
    public PaymentDTO initiatePayment(Long userId, InitiatePaymentRequest req) {
        // --- Idempotency key check (fix #2) ---
        // Return the existing payment if the same idempotency key was already used.
        // This makes the endpoint safe to retry without creating duplicates.
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            var existing = paymentRepository.findByIdempotencyKey(req.getIdempotencyKey());
            if (existing.isPresent()) {
                log.debug("Idempotent replay for key={} paymentId={}", req.getIdempotencyKey(), existing.get().getId());
                return toDTO(existing.get());
            }
        }

        // --- Double-payment prevention with pessimistic lock (fix #1) ---
        // findByOrderIdWithLock acquires PESSIMISTIC_WRITE so concurrent transactions
        // for the same orderId are serialised here, preventing the check-then-insert race.
        if (paymentRepository.findByOrderIdWithLock(req.getOrderId()).isPresent()) {
            throw new DuplicatePaymentException(req.getOrderId());
        }

        // --- Amount & currency validation (fix #3) ---
        // @NotNull @DecimalMin("0.01") on the DTO covers most cases via Bean Validation,
        // but we guard here too so the service is safe when called programmatically.
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }
        if (req.getCurrency() == null || req.getCurrency().isBlank()) {
            throw new IllegalArgumentException("Currency must not be blank");
        }

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(req.getMethod());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid payment method: " + req.getMethod());
        }

        PaymentJpaEntity entity = PaymentJpaEntity.create(
                req.getOrderId(), userId, req.getAmount(),
                req.getCurrency(), method.name(), PaymentStatus.PENDING.name());

        // Store idempotency key so future retries return this payment
        if (req.getIdempotencyKey() != null && !req.getIdempotencyKey().isBlank()) {
            entity.setIdempotencyKey(req.getIdempotencyKey());
        }

        PaymentJpaEntity saved = paymentRepository.save(entity);
        log.debug("Initiated payment {} for order {} userId {}", saved.getId(), req.getOrderId(), userId);

        PaymentDTO dto = toDTO(saved);
        // BANK_TRANSFER → SePay VietQR
        if ("BANK_TRANSFER".equals(method.name())) {
            String qrUrl = sepayQrService.generateQrUrl(req.getOrderId(), req.getAmount());
            dto = PaymentDTO.builder()
                    .id(saved.getId()).orderId(saved.getOrderId()).userId(saved.getUserId())
                    .amount(saved.getAmount()).currency(saved.getCurrency()).method(saved.getMethod())
                    .status(saved.getStatus()).transactionId(saved.getTransactionId())
                    .gatewayResponse(saved.getGatewayResponse()).paidAt(saved.getPaidAt())
                    .notes(saved.getNotes()).createdAt(saved.getCreatedAt())
                    .updatedAt(saved.getUpdatedAt()).version(saved.getVersion())
                    .idempotencyKey(saved.getIdempotencyKey())
                    .refundAmount(saved.getRefundAmount())
                    .qrCodeUrl(qrUrl)
                    .bankCode(sepayQrService.getBankCode())
                    .bankAccount(sepayQrService.getBankAccount())
                    .accountName(sepayQrService.getAccountName())
                    .transferContent(req.getOrderId())
                    .build();
        }
        // MOMO → MoMo pay URL
        else if ("MOMO".equals(method.name())) {
            String payUrl = momoPayUrlService.generatePayUrl(req.getOrderId(), req.getAmount());
            dto = PaymentDTO.builder()
                    .id(saved.getId()).orderId(saved.getOrderId()).userId(saved.getUserId())
                    .amount(saved.getAmount()).currency(saved.getCurrency()).method(saved.getMethod())
                    .status(saved.getStatus()).transactionId(saved.getTransactionId())
                    .gatewayResponse(saved.getGatewayResponse()).paidAt(saved.getPaidAt())
                    .notes(saved.getNotes()).createdAt(saved.getCreatedAt())
                    .updatedAt(saved.getUpdatedAt()).version(saved.getVersion())
                    .idempotencyKey(saved.getIdempotencyKey())
                    .refundAmount(saved.getRefundAmount())
                    .payUrl(payUrl)
                    .build();
        }
        return dto;
    }

    /**
     * Returns a payment by ID.
     *
     * Authorization (fix #5): regular users can only view their own payments;
     * users with the ADMIN role can view any payment.
     * Pass isAdmin=true from the controller when the caller holds ROLE_ADMIN.
     */
    @Transactional(readOnly = true)
    public PaymentDTO getPayment(Long id, Long requestingUserId, boolean isAdmin) {
        PaymentJpaEntity entity = findById(id);
        // Admins bypass the ownership check
        if (!isAdmin && !entity.getUserId().equals(requestingUserId)) {
            throw new PaymentAccessDeniedException(id);
        }
        return toDTO(entity);
    }

    @Transactional(readOnly = true)
    public PaymentDTO getPaymentByOrder(String orderId) {
        return toDTO(paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException(orderId)));
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentDTO> getMyPayments(Long userId, int page, int size) {
        Page<PaymentJpaEntity> pageResult = paymentRepository.findByUserId(
                userId, PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    /**
     * Confirms a PENDING payment, marking it PAID and publishing a domain event.
     *
     * State machine (fix #4): PENDING → PAID only.
     * Event reliability (fix #7): state change and event creation share the same
     * @Transactional boundary; Kafka publishing is async-after-commit so a Kafka
     * failure does not roll back the DB state (acceptable trade-off; full outbox
     * pattern would be the next step for zero message loss).
     */
    @Transactional
    public PaymentDTO confirmPayment(Long id, Long userId, String transactionId) {
        PaymentJpaEntity entity = findById(id);
        if (!entity.getUserId().equals(userId)) {
            throw new PaymentAccessDeniedException(id);
        }
        // Valid transition: PENDING → PAID
        if (!PaymentStatus.PENDING.name().equals(entity.getStatus())) {
            throw new InvalidPaymentStateException(
                    "Cannot confirm payment in state: " + entity.getStatus() + ". Must be PENDING.");
        }
        entity.setStatus(PaymentStatus.PAID.name());
        entity.setPaidAt(Instant.now());
        entity.setTransactionId(transactionId);
        PaymentJpaEntity saved = paymentRepository.save(entity);
        log.debug("Confirmed payment {} for userId {}", id, userId);
        // Publish event within the same transaction boundary (fix #7)
        eventPublisher.publishPaymentCompleted(PaymentCompletedEvent.of(
                saved.getId(), saved.getOrderId(), saved.getUserId(),
                saved.getAmount(), saved.getCurrency(), saved.getTransactionId()));

        // Best-effort auto-create shipment (không rollback payment nếu shipping fail).
        // Lấy full snapshot (address + recipient) từ order — user đã chọn address lúc đặt hàng.
        try {
            var snapshot = orderServiceClient.getOrderSnapshot(saved.getOrderId());
            if (snapshot.isPresent()) {
                Long shipmentId = shippingServiceClient.createShipmentFromSnapshot(
                        saved.getOrderId(), saved.getUserId(), snapshot.get(), null);
                if (shipmentId != null) {
                    log.info("Auto-created shipment {} for paid order {} recipient={}",
                            shipmentId, saved.getOrderId(), snapshot.get().recipientName());
                }
            } else {
                log.warn("No order snapshot for {} — skipping auto-shipment", saved.getOrderId());
            }
        } catch (Exception ex) {
            log.warn("Could not auto-create shipment for order {}: {}",
                    saved.getOrderId(), ex.getMessage());
        }

        return toDTO(saved);
    }

    /**
     * Cancels a PENDING or FAILED payment.
     * State machine (fix #4): PENDING/FAILED → CANCELLED only.
     */
    @Transactional
    public PaymentDTO cancelPayment(Long id, Long userId) {
        PaymentJpaEntity entity = findById(id);
        if (!entity.getUserId().equals(userId)) {
            throw new PaymentAccessDeniedException(id);
        }
        String status = entity.getStatus();
        if (!PaymentStatus.PENDING.name().equals(status) && !PaymentStatus.FAILED.name().equals(status)) {
            throw new InvalidPaymentStateException(
                    "Cannot cancel payment in state: " + status + ". Must be PENDING or FAILED.");
        }
        entity.setStatus(PaymentStatus.CANCELLED.name());
        PaymentJpaEntity saved = paymentRepository.save(entity);
        log.debug("Cancelled payment {} for userId {}", id, userId);
        return toDTO(saved);
    }

    /**
     * Requests a refund for a PAID payment.
     *
     * Idempotency (fix #6): if the payment is already REFUND_REQUESTED, return success
     * immediately so callers can safely retry without triggering an error.
     * State machine (fix #4): PAID → REFUND_REQUESTED only.
     */
    @Transactional
    public PaymentDTO requestRefund(Long id, Long userId, String reason) {
        PaymentJpaEntity entity = findById(id);
        if (!entity.getUserId().equals(userId)) {
            throw new PaymentAccessDeniedException(id);
        }
        // Idempotent: already REFUND_REQUESTED → return current state without error
        if (PaymentStatus.REFUND_REQUESTED.name().equals(entity.getStatus())) {
            log.debug("Refund already requested for payment {} — returning existing state", id);
            return toDTO(entity);
        }
        // Valid transition: PAID → REFUND_REQUESTED
        if (!PaymentStatus.PAID.name().equals(entity.getStatus())) {
            throw new InvalidPaymentStateException(
                    "Cannot request refund for payment in state: " + entity.getStatus() + ". Must be PAID.");
        }
        entity.setStatus(PaymentStatus.REFUND_REQUESTED.name());
        entity.setNotes(reason);
        PaymentJpaEntity saved = paymentRepository.save(entity);
        log.debug("Refund requested for payment {} userId {} reason: {}", id, userId, reason);
        return toDTO(saved);
    }

    /**
     * Processes a refund for a REFUND_REQUESTED payment — admin operation.
     *
     * Idempotency (fix #6): if already REFUNDED, return success without re-processing.
     * Refund amount tracking (fix #8): stores the refund amount and validates it does
     * not exceed the original payment amount.  Supports partial refunds.
     * State machine (fix #4): REFUND_REQUESTED → REFUNDED only.
     */
    @Transactional
    public PaymentDTO processRefund(Long id, BigDecimal refundAmount) {
        PaymentJpaEntity entity = findById(id);

        // Idempotent: already REFUNDED → return current state without error (fix #6)
        if (PaymentStatus.REFUNDED.name().equals(entity.getStatus())) {
            log.debug("Payment {} already REFUNDED — returning existing state (idempotent)", id);
            return toDTO(entity);
        }

        // Valid transition: REFUND_REQUESTED → REFUNDED (fix #4)
        if (!PaymentStatus.REFUND_REQUESTED.name().equals(entity.getStatus())) {
            throw new InvalidPaymentStateException(
                    "Cannot process refund for payment in state: " + entity.getStatus()
                            + ". Must be REFUND_REQUESTED.");
        }

        // Determine and validate refund amount (fix #8)
        BigDecimal effectiveRefund = (refundAmount != null) ? refundAmount : entity.getAmount();
        if (effectiveRefund.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Refund amount must be greater than zero");
        }
        if (effectiveRefund.compareTo(entity.getAmount()) > 0) {
            throw new IllegalArgumentException(
                    "Refund amount " + effectiveRefund + " exceeds original payment amount " + entity.getAmount());
        }

        entity.setStatus(PaymentStatus.REFUNDED.name());
        entity.setRefundAmount(effectiveRefund);
        PaymentJpaEntity saved = paymentRepository.save(entity);
        log.debug("Processed refund for payment {} amount={}", id, effectiveRefund);
        return toDTO(saved);
    }

    // --- private helpers ---

    private PaymentJpaEntity findById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException(id));
    }

    private PaymentDTO toDTO(PaymentJpaEntity e) {
        return PaymentDTO.builder()
                .id(e.getId())
                .orderId(e.getOrderId())
                .userId(e.getUserId())
                .amount(e.getAmount())
                .currency(e.getCurrency())
                .method(e.getMethod())
                .status(e.getStatus())
                .transactionId(e.getTransactionId())
                .gatewayResponse(e.getGatewayResponse())
                .paidAt(e.getPaidAt())
                .notes(e.getNotes())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .version(e.getVersion())
                .idempotencyKey(e.getIdempotencyKey())
                .refundAmount(e.getRefundAmount())
                .build();
    }

    private PageResponse<PaymentDTO> toPageResponse(Page<PaymentJpaEntity> page) {
        List<PaymentDTO> content = page.getContent().stream().map(this::toDTO).toList();
        return PageResponse.<PaymentDTO>builder()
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
