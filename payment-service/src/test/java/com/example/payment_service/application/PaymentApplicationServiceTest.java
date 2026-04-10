package com.example.payment_service.application;

import com.example.payment_service.application.dto.InitiatePaymentRequest;
import com.example.payment_service.application.dto.PaymentDTO;
import com.example.payment_service.domain.PaymentStatus;
import com.example.payment_service.exception.DuplicatePaymentException;
import com.example.payment_service.exception.InvalidPaymentStateException;
import com.example.payment_service.exception.PaymentAccessDeniedException;
import com.example.payment_service.infrastructure.event.PaymentCompletedEvent;
import com.example.payment_service.infrastructure.event.PaymentEventPublisher;
import com.example.payment_service.infrastructure.persistence.PaymentJpaEntity;
import com.example.payment_service.infrastructure.persistence.PaymentJpaRepository;
import com.example.payment_service.infrastructure.sepay.SepayQrService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentApplicationServiceTest {

    @Mock private PaymentJpaRepository paymentRepository;
    @Mock private PaymentEventPublisher eventPublisher;
    @Mock private SepayQrService sepayQrService;

    @InjectMocks
    private PaymentApplicationService service;

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Plain entity — use when the test does not need a DB-assigned id. */
    private PaymentJpaEntity entity(String orderId, Long userId,
                                    BigDecimal amount, String method, String status) {
        return PaymentJpaEntity.create(orderId, userId, amount, "VND", method, status);
    }

    /**
     * Spy-wrapped entity with getId() stubbed to simulate a DB-assigned PK.
     * Use only in tests that actually call getId() (e.g. via toDTO()).
     */
    private PaymentJpaEntity savedEntity(Long id, String orderId, Long userId,
                                          BigDecimal amount, String method, String status) {
        PaymentJpaEntity e = spy(entity(orderId, userId, amount, method, status));
        doReturn(id).when(e).getId();
        return e;
    }

    // ------------------------------------------------------------------
    // initiatePayment() — happy paths
    // ------------------------------------------------------------------

    @Test
    void testInitiatePaymentBankTransfer() {
        when(paymentRepository.findByOrderIdWithLock("ORD-001")).thenReturn(Optional.empty());
        // savedEntity needed: result is mapped to DTO which calls getId()
        PaymentJpaEntity saved = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(saved);
        when(sepayQrService.generateQrUrl("ORD-001", new BigDecimal("500000")))
                .thenReturn("https://qr.sepay.vn/img?acc=123&bank=TCB&amount=500000&des=ORD-001");
        when(sepayQrService.getBankCode()).thenReturn("TCB");
        when(sepayQrService.getBankAccount()).thenReturn("123456789");
        when(sepayQrService.getAccountName()).thenReturn("CONG TY ABC");

        InitiatePaymentRequest req = new InitiatePaymentRequest(
                "ORD-001", new BigDecimal("500000"), "VND", "BANK_TRANSFER");

        PaymentDTO result = service.initiatePayment(10L, req);

        assertThat(result.getQrCodeUrl()).isNotBlank();
        assertThat(result.getQrCodeUrl()).contains("qr.sepay.vn");
        assertThat(result.getBankCode()).isEqualTo("TCB");
        assertThat(result.getBankAccount()).isEqualTo("123456789");
        assertThat(result.getTransferContent()).isEqualTo("ORD-001");
        verify(sepayQrService, times(1)).generateQrUrl("ORD-001", new BigDecimal("500000"));
    }

    @Test
    void testInitiatePaymentNonBankTransfer() {
        // VNPAY is a valid PaymentMethod enum value; no QR is generated
        when(paymentRepository.findByOrderIdWithLock("ORD-002")).thenReturn(Optional.empty());
        PaymentJpaEntity saved = savedEntity(2L, "ORD-002", 10L,
                new BigDecimal("200000"), "VNPAY", "PENDING");
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(saved);

        InitiatePaymentRequest req = new InitiatePaymentRequest(
                "ORD-002", new BigDecimal("200000"), "VND", "VNPAY");

        PaymentDTO result = service.initiatePayment(10L, req);

        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getQrCodeUrl()).isNull();
        verifyNoInteractions(sepayQrService);
    }

    // ------------------------------------------------------------------
    // initiatePayment() — idempotency key
    // ------------------------------------------------------------------

    @Test
    void testInitiatePaymentIdempotencyKeyReturnsExisting() {
        // savedEntity needed: toDTO() calls getId() on the returned entity
        PaymentJpaEntity existing = savedEntity(7L, "ORD-IDEM", 10L,
                new BigDecimal("100000"), "VNPAY", "PENDING");
        when(paymentRepository.findByIdempotencyKey("idem-key-abc")).thenReturn(Optional.of(existing));

        InitiatePaymentRequest req = new InitiatePaymentRequest(
                "ORD-IDEM", new BigDecimal("100000"), "VND", "VNPAY");
        req.setIdempotencyKey("idem-key-abc");

        PaymentDTO result = service.initiatePayment(10L, req);

        // Must return the existing payment without hitting the DB lock or save
        assertThat(result.getId()).isEqualTo(7L);
        verify(paymentRepository, never()).findByOrderIdWithLock(any());
        verify(paymentRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // initiatePayment() — duplicate guard (orderId)
    // ------------------------------------------------------------------

    @Test
    void testDuplicatePayment() {
        // Plain entity sufficient: the method throws before getId() is called
        PaymentJpaEntity existing = entity("ORD-DUP", 10L, new BigDecimal("100000"), "VNPAY", "PENDING");
        when(paymentRepository.findByOrderIdWithLock("ORD-DUP")).thenReturn(Optional.of(existing));

        InitiatePaymentRequest req = new InitiatePaymentRequest(
                "ORD-DUP", new BigDecimal("100000"), "VND", "VNPAY");

        assertThrows(DuplicatePaymentException.class, () -> service.initiatePayment(10L, req));
        verify(paymentRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // confirmPayment()
    // ------------------------------------------------------------------

    @Test
    void testConfirmPayment() {
        PaymentJpaEntity pending = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(pending);
        doNothing().when(eventPublisher).publishPaymentCompleted(any(PaymentCompletedEvent.class));

        PaymentDTO result = service.confirmPayment(1L, 10L, "TXN-XYZ");

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.PAID.name());
        verify(paymentRepository, times(1)).save(pending);
        verify(eventPublisher, times(1)).publishPaymentCompleted(any(PaymentCompletedEvent.class));
    }

    @Test
    void testConfirmPaymentWrongState() {
        // Plain entity: throws before toDTO()/getId() is reached
        PaymentJpaEntity alreadyPaid = entity("ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PAID");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(alreadyPaid));

        assertThrows(InvalidPaymentStateException.class,
                () -> service.confirmPayment(1L, 10L, "TXN-DUPLICATE"));

        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void testConfirmPaymentPublishesCorrectEvent() {
        PaymentJpaEntity pending = savedEntity(3L, "ORD-EVT", 20L,
                new BigDecimal("750000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any())).thenReturn(pending);
        doNothing().when(eventPublisher).publishPaymentCompleted(any());

        service.confirmPayment(3L, 20L, "TXN-EVT");

        ArgumentCaptor<PaymentCompletedEvent> captor =
                ArgumentCaptor.forClass(PaymentCompletedEvent.class);
        verify(eventPublisher).publishPaymentCompleted(captor.capture());
        PaymentCompletedEvent event = captor.getValue();
        assertThat(event.getOrderId()).isEqualTo("ORD-EVT");
        assertThat(event.getUserId()).isEqualTo(20L);
        assertThat(event.getTransactionId()).isEqualTo("TXN-EVT");
    }

    // ------------------------------------------------------------------
    // getPayment() — authorization
    // ------------------------------------------------------------------

    @Test
    void testGetPaymentOwnerCanView() {
        PaymentJpaEntity e = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(e));

        PaymentDTO result = service.getPayment(1L, 10L, false);
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void testGetPaymentOtherUserDenied() {
        // Plain entity: throws before toDTO()/getId() is reached
        PaymentJpaEntity e = entity("ORD-001", 10L, new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(e));

        assertThrows(PaymentAccessDeniedException.class,
                () -> service.getPayment(1L, 99L, false));
    }

    @Test
    void testGetPaymentAdminCanViewAny() {
        PaymentJpaEntity e = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(e));

        // Admin (isAdmin=true) bypasses ownership check
        PaymentDTO result = service.getPayment(1L, 99L, true);
        assertThat(result.getId()).isEqualTo(1L);
    }

    // ------------------------------------------------------------------
    // requestRefund() — state machine + idempotency
    // ------------------------------------------------------------------

    @Test
    void testRefundPaidPayment() {
        PaymentJpaEntity paid = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "PAID");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(paid));
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(paid);

        PaymentDTO result = service.requestRefund(1L, 10L, "Customer changed mind");

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REFUND_REQUESTED.name());
        verify(paymentRepository, times(1)).save(paid);
    }

    @Test
    void testRefundNonPaidPaymentThrows() {
        // Plain entity: throws before toDTO()/getId() is reached
        PaymentJpaEntity pending = entity("ORD-001", 10L, new BigDecimal("500000"), "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(pending));

        assertThrows(InvalidPaymentStateException.class,
                () -> service.requestRefund(1L, 10L, "mistake"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void testRequestRefundIdempotentWhenAlreadyRequested() {
        // savedEntity needed: returns toDTO() on the existing entity
        PaymentJpaEntity alreadyRequested = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "REFUND_REQUESTED");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(alreadyRequested));

        PaymentDTO result = service.requestRefund(1L, 10L, "retry");

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REFUND_REQUESTED.name());
        verify(paymentRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // processRefund() — idempotency + refund amount tracking
    // ------------------------------------------------------------------

    @Test
    void testProcessRefundFullAmount() {
        PaymentJpaEntity requested = savedEntity(1L, "ORD-001", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "REFUND_REQUESTED");
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(requested));
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(requested);

        // null refundAmount → full refund of payment amount
        PaymentDTO result = service.processRefund(1L, null);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REFUNDED.name());
        verify(paymentRepository, times(1)).save(requested);
    }

    @Test
    void testProcessRefundPartialAmount() {
        PaymentJpaEntity requested = savedEntity(2L, "ORD-002", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "REFUND_REQUESTED");
        when(paymentRepository.findById(2L)).thenReturn(Optional.of(requested));
        when(paymentRepository.save(any(PaymentJpaEntity.class))).thenReturn(requested);

        service.processRefund(2L, new BigDecimal("200000"));

        // Verify the refund amount was stored on the entity
        verify(requested).setRefundAmount(new BigDecimal("200000"));
        verify(paymentRepository, times(1)).save(requested);
    }

    @Test
    void testProcessRefundAmountExceedsOriginalThrows() {
        // Plain entity: throws before toDTO()/getId() is reached
        PaymentJpaEntity requested = entity("ORD-003", 10L, new BigDecimal("500000"),
                "BANK_TRANSFER", "REFUND_REQUESTED");
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(requested));

        assertThrows(IllegalArgumentException.class,
                () -> service.processRefund(3L, new BigDecimal("600000")));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void testProcessRefundIdempotentWhenAlreadyRefunded() {
        // savedEntity needed: returns toDTO() on the existing entity
        PaymentJpaEntity alreadyRefunded = savedEntity(4L, "ORD-004", 10L,
                new BigDecimal("500000"), "BANK_TRANSFER", "REFUNDED");
        when(paymentRepository.findById(4L)).thenReturn(Optional.of(alreadyRefunded));

        PaymentDTO result = service.processRefund(4L, null);

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.REFUNDED.name());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void testProcessRefundWrongStateThrows() {
        // Plain entity: throws before toDTO()/getId() is reached
        PaymentJpaEntity pending = entity("ORD-005", 10L, new BigDecimal("500000"),
                "BANK_TRANSFER", "PENDING");
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(pending));

        assertThrows(InvalidPaymentStateException.class,
                () -> service.processRefund(5L, null));
        verify(paymentRepository, never()).save(any());
    }
}
