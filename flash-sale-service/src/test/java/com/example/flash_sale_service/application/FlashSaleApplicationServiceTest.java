package com.example.flash_sale_service.application;

import com.example.flash_sale_service.application.dto.AvailabilityResponse;
import com.example.flash_sale_service.application.dto.CreateFlashSaleRequest;
import com.example.flash_sale_service.application.dto.FlashSaleDTO;
import com.example.flash_sale_service.application.dto.ParticipateResponse;
import com.example.flash_sale_service.exception.FlashSaleFullException;
import com.example.flash_sale_service.exception.FlashSaleNotActiveException;
import com.example.flash_sale_service.exception.FlashSaleNotFoundException;
import com.example.flash_sale_service.exception.InvalidFlashSaleStateException;
import com.example.flash_sale_service.infrastructure.persistence.FlashSaleJpaEntity;
import com.example.flash_sale_service.infrastructure.persistence.FlashSaleJpaRepository;
import com.example.flash_sale_service.infrastructure.persistence.FlashSaleParticipation;
import com.example.flash_sale_service.infrastructure.persistence.FlashSaleParticipationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FlashSaleApplicationServiceTest {

    @Mock
    private FlashSaleJpaRepository repository;

    @Mock
    private FlashSaleParticipationRepository participationRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private FlashSaleApplicationService service;

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private FlashSaleJpaEntity makeActiveEntity() {
        FlashSaleJpaEntity e = new FlashSaleJpaEntity();
        e.setProductId("PROD-1");
        e.setProductName("Test Product");
        e.setOriginalPrice(new BigDecimal("100.00"));
        e.setSalePrice(new BigDecimal("60.00"));
        e.setTotalSlots(10);
        e.setReservedSlots(2);
        e.setMaxPerUser(1);
        e.setStartTime(Instant.now().minus(1, ChronoUnit.HOURS));
        e.setEndTime(Instant.now().plus(1, ChronoUnit.HOURS));
        e.setStatus("ACTIVE");
        return e;
    }

    private CreateFlashSaleRequest makeCreateRequest() {
        CreateFlashSaleRequest req = new CreateFlashSaleRequest();
        req.setProductId("PROD-1");
        req.setProductName("Test Product");
        req.setOriginalPrice(new BigDecimal("100.00"));
        req.setSalePrice(new BigDecimal("60.00"));
        req.setTotalSlots(10);
        req.setMaxPerUser(1);
        // startTime in 1h, endTime in 2h — satisfies @Future and min-duration constraints
        req.setStartTime(Instant.now().plus(1, ChronoUnit.HOURS));
        req.setEndTime(Instant.now().plus(2, ChronoUnit.HOURS));
        return req;
    }

    // -----------------------------------------------------------------------
    // createSale
    // -----------------------------------------------------------------------

    @Test
    void createSale_success_returnsDTO() {
        CreateFlashSaleRequest req = makeCreateRequest();
        FlashSaleJpaEntity saved = makeActiveEntity();
        saved.setStatus("SCHEDULED");
        given(repository.save(any(FlashSaleJpaEntity.class))).willReturn(saved);

        FlashSaleDTO result = service.createSale(req);

        assertThat(result.getProductId()).isEqualTo("PROD-1");
        assertThat(result.getStatus()).isEqualTo("SCHEDULED");
        verify(repository).save(any(FlashSaleJpaEntity.class));
    }

    @Test
    void createSale_throwsIllegalArgument_whenStartTimeAfterEndTime() {
        CreateFlashSaleRequest req = makeCreateRequest();
        req.setStartTime(Instant.now().plus(2, ChronoUnit.HOURS));
        req.setEndTime(Instant.now().plus(1, ChronoUnit.HOURS));

        assertThatThrownBy(() -> service.createSale(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("startTime");
        verify(repository, never()).save(any());
    }

    @Test
    void createSale_throwsIllegalArgument_whenSalePriceNotLessThanOriginal() {
        CreateFlashSaleRequest req = makeCreateRequest();
        req.setSalePrice(new BigDecimal("100.00"));

        assertThatThrownBy(() -> service.createSale(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("salePrice");
        verify(repository, never()).save(any());
    }

    @Test
    void createSale_throwsIllegalArgument_whenDurationLessThan5Minutes() {
        CreateFlashSaleRequest req = makeCreateRequest();
        // 3-minute window — below minimum
        req.setStartTime(Instant.now().plus(1, ChronoUnit.HOURS));
        req.setEndTime(req.getStartTime().plus(3, ChronoUnit.MINUTES));

        assertThatThrownBy(() -> service.createSale(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5 minutes");
        verify(repository, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // getSale
    // -----------------------------------------------------------------------

    @Test
    void getSale_success_returnsDTO() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        FlashSaleDTO result = service.getSale(1L);

        assertThat(result.getProductId()).isEqualTo("PROD-1");
    }

    @Test
    void getSale_throwsNotFound_whenIdNotExist() {
        given(repository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSale(99L))
                .isInstanceOf(FlashSaleNotFoundException.class)
                .hasMessageContaining("99");
    }

    // -----------------------------------------------------------------------
    // activateSale
    // -----------------------------------------------------------------------

    @Test
    void activateSale_success_transitionsToActive() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStatus("SCHEDULED");
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(repository.save(any())).willReturn(entity);

        service.activateSale(1L);

        assertThat(entity.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void activateSale_throwsInvalidState_whenNotScheduled() {
        FlashSaleJpaEntity entity = makeActiveEntity(); // status=ACTIVE
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.activateSale(1L))
                .isInstanceOf(InvalidFlashSaleStateException.class)
                .hasMessageContaining("SCHEDULED");
    }

    // -----------------------------------------------------------------------
    // endSale
    // -----------------------------------------------------------------------

    @Test
    void endSale_success_transitionsToEnded() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(repository.save(any())).willReturn(entity);

        service.endSale(1L);

        assertThat(entity.getStatus()).isEqualTo("ENDED");
    }

    @Test
    void endSale_throwsInvalidState_whenNotActive() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStatus("SCHEDULED");
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.endSale(1L))
                .isInstanceOf(InvalidFlashSaleStateException.class)
                .hasMessageContaining("ACTIVE");
    }

    // -----------------------------------------------------------------------
    // cancelSale
    // -----------------------------------------------------------------------

    @Test
    void cancelSale_success_fromActive() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(repository.save(any())).willReturn(entity);

        service.cancelSale(1L);

        assertThat(entity.getStatus()).isEqualTo("CANCELLED");
    }

    @Test
    void cancelSale_throwsInvalidState_whenEnded() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStatus("ENDED");
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.cancelSale(1L))
                .isInstanceOf(InvalidFlashSaleStateException.class)
                .hasMessageContaining("ENDED");
    }

    // -----------------------------------------------------------------------
    // participate
    // -----------------------------------------------------------------------

    @Test
    void participate_success_decrementsSlotAndUpdatesDB() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(participationRepository.sumQuantityBySaleIdAndUserId(1L, 42L)).willReturn(0);
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString())).willReturn(true);
        given(valueOperations.decrement(anyString())).willReturn(7L);
        given(repository.findByIdWithLock(1L)).willReturn(Optional.of(entity));
        given(repository.save(any())).willReturn(entity);
        given(participationRepository.save(any(FlashSaleParticipation.class)))
                .willAnswer(inv -> inv.getArgument(0));

        ParticipateResponse response = service.participate(1L, 42L);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getRemainingSlots()).isEqualTo(7);
        assertThat(response.getUserId()).isEqualTo(42L);
        assertThat(response.getSaleId()).isEqualTo(1L);
        assertThat(entity.getReservedSlots()).isEqualTo(3);
        verify(participationRepository).save(any(FlashSaleParticipation.class));
    }

    @Test
    void participate_throwsFlashSaleFull_whenRemainingNegative() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(participationRepository.sumQuantityBySaleIdAndUserId(1L, 42L)).willReturn(0);
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString())).willReturn(false);
        given(valueOperations.decrement(anyString())).willReturn(-1L);

        assertThatThrownBy(() -> service.participate(1L, 42L))
                .isInstanceOf(FlashSaleFullException.class)
                .hasMessageContaining("1");

        verify(valueOperations).increment(anyString());
        verify(repository, never()).save(any());
    }

    @Test
    void participate_throwsFlashSaleFull_whenUserExceedsMaxPerUser() {
        FlashSaleJpaEntity entity = makeActiveEntity(); // maxPerUser=1
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        // User has already claimed 1 slot — equals maxPerUser
        given(participationRepository.sumQuantityBySaleIdAndUserId(1L, 42L)).willReturn(1);

        assertThatThrownBy(() -> service.participate(1L, 42L))
                .isInstanceOf(FlashSaleFullException.class);

        verify(redisTemplate, never()).opsForValue();
        verify(repository, never()).save(any());
    }

    @Test
    void participate_throwsNotActive_whenStatusNotActive() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStatus("SCHEDULED");
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.participate(1L, 42L))
                .isInstanceOf(FlashSaleNotActiveException.class);

        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void participate_throwsNotActive_whenOutsideTimeWindow() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setEndTime(Instant.now().minus(1, ChronoUnit.HOURS));
        given(repository.findById(1L)).willReturn(Optional.of(entity));

        assertThatThrownBy(() -> service.participate(1L, 42L))
                .isInstanceOf(FlashSaleNotActiveException.class);

        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void participate_rollsBackRedis_whenSaleExpiredAfterLockAcquisition() {
        FlashSaleJpaEntity snapshot = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(snapshot));
        given(participationRepository.sumQuantityBySaleIdAndUserId(1L, 42L)).willReturn(0);
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString())).willReturn(true);
        given(valueOperations.decrement(anyString())).willReturn(5L);

        // The locked entity returned has ENDED status (expired between check and lock)
        FlashSaleJpaEntity lockedExpired = makeActiveEntity();
        lockedExpired.setStatus("ENDED");
        given(repository.findByIdWithLock(1L)).willReturn(Optional.of(lockedExpired));

        assertThatThrownBy(() -> service.participate(1L, 42L))
                .isInstanceOf(FlashSaleNotActiveException.class);

        // Redis must be rolled back
        verify(valueOperations).increment(anyString());
        verify(repository, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // checkAvailability  (Fix #4: time-window awareness)
    // -----------------------------------------------------------------------

    @Test
    void checkAvailability_returnsRedisCountWhenPresent() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(anyString())).willReturn("5");

        AvailabilityResponse response = service.checkAvailability(1L);

        assertThat(response.getRemainingSlots()).isEqualTo(5);
        assertThat(response.isAvailable()).isTrue();
        assertThat(response.getReason()).isNull();
        assertThat(response.getTotalSlots()).isEqualTo(10);
        assertThat(response.getReservedSlots()).isEqualTo(2);
    }

    @Test
    void checkAvailability_fallsBackToDBWhenRedisEmpty() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(anyString())).willReturn(null);

        AvailabilityResponse response = service.checkAvailability(1L);

        assertThat(response.getRemainingSlots()).isEqualTo(8); // 10 - 2
        assertThat(response.isAvailable()).isTrue();
    }

    @Test
    void checkAvailability_availableIsFalse_whenNotActive() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStatus("ENDED");
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(anyString())).willReturn("5");

        AvailabilityResponse response = service.checkAvailability(1L);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReason()).contains("ENDED");
    }

    @Test
    void checkAvailability_availableIsFalse_whenBeforeStartTime() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        // Push start/end into the future so now is before startTime
        entity.setStartTime(Instant.now().plus(1, ChronoUnit.HOURS));
        entity.setEndTime(Instant.now().plus(2, ChronoUnit.HOURS));
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(anyString())).willReturn("5");

        AvailabilityResponse response = service.checkAvailability(1L);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReason()).contains("not started");
    }

    @Test
    void checkAvailability_availableIsFalse_whenAfterEndTime() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        entity.setStartTime(Instant.now().minus(2, ChronoUnit.HOURS));
        entity.setEndTime(Instant.now().minus(1, ChronoUnit.HOURS));
        given(repository.findById(1L)).willReturn(Optional.of(entity));
        given(redisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(anyString())).willReturn("5");

        AvailabilityResponse response = service.checkAvailability(1L);

        assertThat(response.isAvailable()).isFalse();
        assertThat(response.getReason()).contains("ended");
    }

    // -----------------------------------------------------------------------
    // listActiveSales / listAllSales
    // -----------------------------------------------------------------------

    @Test
    void listActiveSales_returnsPageResponse() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        Page<FlashSaleJpaEntity> page = new PageImpl<>(List.of(entity));
        given(repository.findActiveSales(any(Instant.class), any(Pageable.class))).willReturn(page);

        var result = service.listActiveSales(0, 10);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void listAllSales_returnsPageResponse() {
        FlashSaleJpaEntity entity = makeActiveEntity();
        Page<FlashSaleJpaEntity> page = new PageImpl<>(List.of(entity));
        given(repository.findAll(any(Pageable.class))).willReturn(page);

        var result = service.listAllSales(0, 10);

        assertThat(result.getContent()).hasSize(1);
    }
}
