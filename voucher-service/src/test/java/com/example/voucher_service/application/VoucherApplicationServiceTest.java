package com.example.voucher_service.application;

import com.example.voucher_service.application.dto.ApplyVoucherResponse;
import com.example.voucher_service.application.dto.CreateVoucherRequest;
import com.example.voucher_service.application.dto.VoucherDTO;
import com.example.voucher_service.exception.DuplicateVoucherException;
import com.example.voucher_service.exception.VoucherExpiredException;
import com.example.voucher_service.exception.VoucherInactiveException;
import com.example.voucher_service.exception.VoucherMinOrderException;
import com.example.voucher_service.exception.VoucherNotFoundException;
import com.example.voucher_service.exception.VoucherUsageLimitException;
import com.example.voucher_service.infrastructure.persistence.VoucherJpaEntity;
import com.example.voucher_service.infrastructure.persistence.VoucherJpaRepository;
import com.example.voucher_service.infrastructure.persistence.VoucherUsageRecord;
import com.example.voucher_service.infrastructure.persistence.VoucherUsageRecordRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VoucherApplicationServiceTest {

    @Mock
    private VoucherJpaRepository voucherRepository;

    @Mock
    private VoucherUsageRecordRepository usageRecordRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private VoucherApplicationService service;

    // --- constants used across tests ---
    private static final Long USER_ID = 42L;
    private static final String ORDER_ID = "order-abc-123";

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Builds a valid persisted-style entity (code=TEST10, PERCENTAGE 10%). */
    private VoucherJpaEntity makeVoucher() {
        VoucherJpaEntity e = new VoucherJpaEntity();
        e.setCode("TEST10");
        e.setType("PERCENTAGE");
        e.setDiscountValue(BigDecimal.TEN);
        e.setActive(true);
        e.setStartDate(Instant.now().minus(1, ChronoUnit.DAYS));
        e.setEndDate(Instant.now().plus(30, ChronoUnit.DAYS));
        e.setUsageLimit(null);
        e.setUsedCount(0);
        e.setMinOrderAmount(null);
        return e;
    }

    /** Builds a matching CreateVoucherRequest. */
    private CreateVoucherRequest makeCreateRequest() {
        CreateVoucherRequest req = new CreateVoucherRequest();
        req.setCode("TEST10");
        req.setType("PERCENTAGE");
        req.setDiscountValue(BigDecimal.TEN);
        req.setStartDate(Instant.now().minus(1, ChronoUnit.DAYS));
        req.setEndDate(Instant.now().plus(30, ChronoUnit.DAYS));
        req.setUsageLimit(null);
        req.setMinOrderAmount(null);
        req.setMaxDiscountAmount(null);
        return req;
    }

    // -----------------------------------------------------------------------
    // createVoucher
    // -----------------------------------------------------------------------

    @Test
    void createVoucher_success_returnsDtoWithSameFields() {
        CreateVoucherRequest req = makeCreateRequest();
        VoucherJpaEntity saved = makeVoucher();
        given(voucherRepository.save(any(VoucherJpaEntity.class))).willReturn(saved);

        VoucherDTO result = service.createVoucher(req);

        assertThat(result.getCode()).isEqualTo("TEST10");
        assertThat(result.getType()).isEqualTo("PERCENTAGE");
        assertThat(result.getDiscountValue()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(result.isActive()).isTrue();
        verify(voucherRepository).save(any(VoucherJpaEntity.class));
    }

    @Test
    void createVoucher_codeIsUpperCasedAndTrimmed() {
        CreateVoucherRequest req = makeCreateRequest();
        req.setCode("  test10  ");
        VoucherJpaEntity saved = makeVoucher();
        given(voucherRepository.save(any(VoucherJpaEntity.class))).willReturn(saved);

        service.createVoucher(req);

        ArgumentCaptor<VoucherJpaEntity> captor = ArgumentCaptor.forClass(VoucherJpaEntity.class);
        verify(voucherRepository).save(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("TEST10");
    }

    @Test
    void createVoucher_throwsDuplicateVoucherException_whenDataIntegrityViolationThrown() {
        CreateVoucherRequest req = makeCreateRequest();
        given(voucherRepository.save(any(VoucherJpaEntity.class)))
                .willThrow(new DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> service.createVoucher(req))
                .isInstanceOf(DuplicateVoucherException.class)
                .hasMessageContaining("TEST10");
    }

    @Test
    void createVoucher_throwsIllegalArgument_whenPercentageDiscountExceeds100() {
        CreateVoucherRequest req = makeCreateRequest();
        req.setDiscountValue(new BigDecimal("101"));

        assertThatThrownBy(() -> service.createVoucher(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("100");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void createVoucher_throwsIllegalArgument_whenStartDateAfterEndDate() {
        CreateVoucherRequest req = makeCreateRequest();
        req.setType("FIXED_AMOUNT");
        req.setDiscountValue(new BigDecimal("20"));
        req.setStartDate(Instant.now().plus(10, ChronoUnit.DAYS));
        req.setEndDate(Instant.now().plus(5, ChronoUnit.DAYS));

        assertThatThrownBy(() -> service.createVoucher(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("startDate");
        verify(voucherRepository, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // getVoucher
    // -----------------------------------------------------------------------

    @Test
    void getVoucher_success_returnsDto() {
        VoucherJpaEntity entity = makeVoucher();
        given(voucherRepository.findById(1L)).willReturn(Optional.of(entity));

        VoucherDTO result = service.getVoucher(1L);

        assertThat(result.getCode()).isEqualTo("TEST10");
    }

    @Test
    void getVoucher_throwsVoucherNotFoundException_whenIdNotFound() {
        given(voucherRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.getVoucher(99L))
                .isInstanceOf(VoucherNotFoundException.class)
                .hasMessageContaining("99");
    }

    // -----------------------------------------------------------------------
    // getVoucherByCode
    // -----------------------------------------------------------------------

    @Test
    void getVoucherByCode_success_returnsDto() {
        VoucherJpaEntity entity = makeVoucher();
        given(voucherRepository.findByCode("TEST10")).willReturn(Optional.of(entity));

        VoucherDTO result = service.getVoucherByCode("TEST10");

        assertThat(result.getCode()).isEqualTo("TEST10");
        assertThat(result.getType()).isEqualTo("PERCENTAGE");
    }

    @Test
    void getVoucherByCode_throwsVoucherNotFoundException_whenCodeNotFound() {
        given(voucherRepository.findByCode("NOPE")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.getVoucherByCode("NOPE"))
                .isInstanceOf(VoucherNotFoundException.class)
                .hasMessageContaining("NOPE");
    }

    // -----------------------------------------------------------------------
    // validateAndApply — basic discount calculation
    // -----------------------------------------------------------------------

    @Test
    void validateAndApply_fixedAmount_returnsCorrectDiscountAndFinalAmount() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setType("FIXED_AMOUNT");
        entity.setDiscountValue(new BigDecimal("20.00"));
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("150.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("20.00"));
        assertThat(resp.getFinalAmount()).isEqualByComparingTo(new BigDecimal("130.00"));
        assertThat(resp.getCode()).isEqualTo("TEST10");
    }

    @Test
    void validateAndApply_percentage_returnsCorrectDiscount() {
        VoucherJpaEntity entity = makeVoucher(); // PERCENTAGE 10%
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("200.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("20.00"));
        assertThat(resp.getFinalAmount()).isEqualByComparingTo(new BigDecimal("180.00"));
    }

    @Test
    void validateAndApply_percentage_withMaxDiscountCap_capsDiscountAtMax() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setDiscountValue(new BigDecimal("50"));
        entity.setMaxDiscountAmount(new BigDecimal("100.00"));
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("500.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getDiscountAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(resp.getFinalAmount()).isEqualByComparingTo(new BigDecimal("400.00"));
    }

    // -----------------------------------------------------------------------
    // validateAndApply — validation failures
    // -----------------------------------------------------------------------

    @Test
    void validateAndApply_throwsVoucherInactiveException_whenVoucherNotActive() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setActive(false);
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherInactiveException.class)
                .hasMessageContaining("TEST10");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_throwsVoucherExpiredException_whenEndDateInPast() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setEndDate(Instant.now().minus(1, ChronoUnit.DAYS));
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherExpiredException.class)
                .hasMessageContaining("TEST10");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_throwsVoucherExpiredException_whenStartDateInFuture() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setStartDate(Instant.now().plus(1, ChronoUnit.DAYS));
        entity.setEndDate(Instant.now().plus(30, ChronoUnit.DAYS));
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherExpiredException.class)
                .hasMessageContaining("TEST10");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_throwsVoucherUsageLimitException_whenUsedCountMeetsLimit() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsageLimit(5);
        entity.setUsedCount(5);
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherUsageLimitException.class)
                .hasMessageContaining("TEST10");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_throwsVoucherMinOrderException_whenOrderAmountBelowMinimum() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setMinOrderAmount(new BigDecimal("200.00"));
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("150.00"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherMinOrderException.class)
                .hasMessageContaining("TEST10");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_incrementsUsedCountByOne_onSuccess() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsedCount(3);
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        service.validateAndApply("TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, null);

        ArgumentCaptor<VoucherJpaEntity> captor = ArgumentCaptor.forClass(VoucherJpaEntity.class);
        verify(voucherRepository).save(captor.capture());
        assertThat(captor.getValue().getUsedCount()).isEqualTo(4);
    }

    // -----------------------------------------------------------------------
    // validateAndApply — Fix 1: per-user limit
    // -----------------------------------------------------------------------

    @Test
    void validateAndApply_throwsVoucherUsageLimitException_whenPerUserLimitExceeded() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsageLimitPerUser(2);
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        // simulate user has already used it twice
        given(usageRecordRepository.countByVoucherIdAndUserId(any(), eq(USER_ID))).willReturn(2L);

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(VoucherUsageLimitException.class)
                .hasMessageContaining("per user");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_allowsApply_whenUserIsUnderPerUserLimit() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsageLimitPerUser(3);
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(usageRecordRepository.countByVoucherIdAndUserId(any(), eq(USER_ID))).willReturn(1L);
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getCode()).isEqualTo("TEST10");
    }

    @Test
    void validateAndApply_savesUsageRecord_onSuccess() {
        VoucherJpaEntity entity = makeVoucher();
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        service.validateAndApply("TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, null);

        ArgumentCaptor<VoucherUsageRecord> captor = ArgumentCaptor.forClass(VoucherUsageRecord.class);
        verify(usageRecordRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getOrderId()).isEqualTo(ORDER_ID);
    }

    // -----------------------------------------------------------------------
    // validateAndApply — Fix 6: targetUserIds restriction
    // -----------------------------------------------------------------------

    @Test
    void validateAndApply_throwsIllegalArgument_whenUserNotInTargetUserIds() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setTargetUserIds("10,20,30"); // userId 42 not in list
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not applicable for this user");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_allowsApply_whenUserInTargetUserIds() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setTargetUserIds("10,42,30"); // USER_ID=42 is allowed
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getCode()).isEqualTo("TEST10");
    }

    // -----------------------------------------------------------------------
    // validateAndApply — Fix 6: applicableProductIds restriction
    // -----------------------------------------------------------------------

    @Test
    void validateAndApply_throwsIllegalArgument_whenNoProductOverlapWithApplicableProductIds() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setApplicableProductIds("100,200,300");
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));

        // order has products 400,500 — no overlap
        assertThatThrownBy(() -> service.validateAndApply(
                "TEST10", new BigDecimal("100"), USER_ID, ORDER_ID, List.of(400L, 500L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not applicable for any product");
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void validateAndApply_allowsApply_whenProductOverlapExists() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setApplicableProductIds("100,200,300");
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        // order contains product 200 which is in the allowed list
        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, List.of(200L, 500L));

        assertThat(resp.getCode()).isEqualTo("TEST10");
    }

    @Test
    void validateAndApply_skipsProductCheck_whenApplicableProductIdsIsNull() {
        VoucherJpaEntity entity = makeVoucher();
        // applicableProductIds not set — voucher applies to all products
        given(voucherRepository.findByCodeForUpdate("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);
        given(usageRecordRepository.save(any())).willReturn(new VoucherUsageRecord());

        // productIds not provided either — should still succeed
        ApplyVoucherResponse resp = service.validateAndApply(
                "TEST10", new BigDecimal("100.00"), USER_ID, ORDER_ID, null);

        assertThat(resp.getCode()).isEqualTo("TEST10");
    }

    // -----------------------------------------------------------------------
    // releaseVoucher — Fix 3: idempotent release
    // -----------------------------------------------------------------------

    @Test
    void releaseVoucher_decrementsUsedCountAndDeletesRecord_whenRecordExists() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsedCount(2);
        VoucherUsageRecord record = new VoucherUsageRecord(1L, USER_ID, ORDER_ID);
        given(usageRecordRepository.findByOrderId(ORDER_ID)).willReturn(Optional.of(record));
        given(voucherRepository.findByCode("TEST10")).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);

        service.releaseVoucher("TEST10", ORDER_ID);

        ArgumentCaptor<VoucherJpaEntity> captor = ArgumentCaptor.forClass(VoucherJpaEntity.class);
        verify(voucherRepository).save(captor.capture());
        assertThat(captor.getValue().getUsedCount()).isEqualTo(1);
        verify(usageRecordRepository).deleteByOrderId(ORDER_ID);
    }

    @Test
    void releaseVoucher_isNoOp_whenNoUsageRecordExistsForOrderId() {
        given(usageRecordRepository.findByOrderId(ORDER_ID)).willReturn(Optional.empty());

        // Should not throw and should not touch the voucher
        service.releaseVoucher("TEST10", ORDER_ID);

        verify(voucherRepository, never()).findByCode(anyString());
        verify(voucherRepository, never()).save(any());
    }

    @Test
    void releaseVoucher_doesNotDecrementBelowZero_whenUsedCountAlreadyZero() {
        VoucherJpaEntity entity = makeVoucher();
        entity.setUsedCount(0);
        VoucherUsageRecord record = new VoucherUsageRecord(1L, USER_ID, ORDER_ID);
        given(usageRecordRepository.findByOrderId(ORDER_ID)).willReturn(Optional.of(record));
        given(voucherRepository.findByCode("TEST10")).willReturn(Optional.of(entity));

        service.releaseVoucher("TEST10", ORDER_ID);

        // save must NOT be called — usedCount stays 0
        verify(voucherRepository, never()).save(any());
        // record is still deleted to stay idempotent
        verify(usageRecordRepository).deleteByOrderId(ORDER_ID);
    }

    // -----------------------------------------------------------------------
    // deactivateVoucher
    // -----------------------------------------------------------------------

    @Test
    void deactivateVoucher_setsActiveFalseAndPersists() {
        VoucherJpaEntity entity = makeVoucher();
        assertThat(entity.isActive()).isTrue();
        given(voucherRepository.findById(1L)).willReturn(Optional.of(entity));
        given(voucherRepository.save(any())).willReturn(entity);

        service.deactivateVoucher(1L);

        ArgumentCaptor<VoucherJpaEntity> captor = ArgumentCaptor.forClass(VoucherJpaEntity.class);
        verify(voucherRepository).save(captor.capture());
        assertThat(captor.getValue().isActive()).isFalse();
    }
}
