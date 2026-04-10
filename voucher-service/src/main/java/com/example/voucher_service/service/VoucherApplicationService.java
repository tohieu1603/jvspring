package com.example.voucher_service.service;

import com.example.voucher_service.dto.ApplyVoucherResponse;
import com.example.voucher_service.dto.CreateVoucherRequest;
import com.example.voucher_service.dto.UpdateVoucherRequest;
import com.example.voucher_service.dto.VoucherDTO;
import com.example.voucher_service.exception.DuplicateVoucherException;
import com.example.voucher_service.exception.VoucherExpiredException;
import com.example.voucher_service.exception.VoucherInactiveException;
import com.example.voucher_service.exception.VoucherMinOrderException;
import com.example.voucher_service.exception.VoucherNotFoundException;
import com.example.voucher_service.exception.VoucherUsageLimitException;
import com.example.voucher_service.entity.VoucherJpaEntity;
import com.example.voucher_service.repository.VoucherJpaRepository;
import com.example.voucher_service.entity.VoucherUsageRecord;
import com.example.voucher_service.repository.VoucherUsageRecordRepository;
import com.microservices.common.dto.PageResponse;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class VoucherApplicationService {

    private static final Logger log = LoggerFactory.getLogger(VoucherApplicationService.class);

    private static final String PERCENTAGE = "PERCENTAGE";

    private final VoucherJpaRepository voucherRepository;
    private final VoucherUsageRecordRepository usageRecordRepository;
    private final EntityManager entityManager;

    public VoucherApplicationService(
            VoucherJpaRepository voucherRepository,
            VoucherUsageRecordRepository usageRecordRepository,
            EntityManager entityManager) {
        this.voucherRepository = voucherRepository;
        this.usageRecordRepository = usageRecordRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public VoucherDTO createVoucher(CreateVoucherRequest req) {
        String code = req.getCode().trim().toUpperCase();

        // Fix 4: validate PERCENTAGE discount <= 100 BEFORE saving
        if (PERCENTAGE.equals(req.getType()) && req.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Percentage discount cannot exceed 100");
        }

        // Fix 5: validate startDate < endDate BEFORE saving
        if (req.getStartDate() != null && req.getEndDate() != null
                && !req.getStartDate().isBefore(req.getEndDate())) {
            throw new IllegalArgumentException("startDate must be before endDate");
        }

        VoucherJpaEntity entity = new VoucherJpaEntity();
        entity.setCode(code);
        entity.setType(req.getType());
        entity.setDiscountValue(req.getDiscountValue());
        entity.setMinOrderAmount(req.getMinOrderAmount());
        entity.setMaxDiscountAmount(req.getMaxDiscountAmount());
        entity.setUsageLimit(req.getUsageLimit());
        entity.setUsageLimitPerUser(req.getUsageLimitPerUser());
        entity.setStartDate(req.getStartDate());
        entity.setEndDate(req.getEndDate());
        entity.setDescription(req.getDescription());

        try {
            VoucherJpaEntity saved = voucherRepository.save(entity);
            log.debug("Created voucher {} id={}", saved.getCode(), saved.getId());
            return toDTO(saved);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new DuplicateVoucherException(code);
        }
    }

    @Transactional(readOnly = true)
    public VoucherDTO getVoucher(Long id) {
        return toDTO(findById(id));
    }

    @Transactional(readOnly = true)
    public VoucherDTO getVoucherByCode(String code) {
        return toDTO(findByCode(code));
    }

    @Transactional(readOnly = true)
    public PageResponse<VoucherDTO> listVouchers(int page, int size) {
        Page<VoucherJpaEntity> pageResult = voucherRepository.findAll(PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    @Transactional(readOnly = true)
    public PageResponse<VoucherDTO> listActiveVouchers(int page, int size) {
        Page<VoucherJpaEntity> pageResult = voucherRepository.findByActiveTrue(PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    @Transactional
    public VoucherDTO updateVoucher(Long id, UpdateVoucherRequest req) {
        VoucherJpaEntity entity = findById(id);

        if (req.getType() != null) entity.setType(req.getType());
        if (req.getDiscountValue() != null) entity.setDiscountValue(req.getDiscountValue());
        if (req.getMinOrderAmount() != null) entity.setMinOrderAmount(req.getMinOrderAmount());
        if (req.getMaxDiscountAmount() != null) entity.setMaxDiscountAmount(req.getMaxDiscountAmount());
        if (req.getUsageLimit() != null) entity.setUsageLimit(req.getUsageLimit());
        if (req.getStartDate() != null) entity.setStartDate(req.getStartDate());
        if (req.getEndDate() != null) entity.setEndDate(req.getEndDate());
        if (req.getActive() != null) entity.setActive(req.getActive());
        if (req.getDescription() != null) entity.setDescription(req.getDescription());

        VoucherJpaEntity saved = voucherRepository.save(entity);
        log.debug("Updated voucher id={}", id);
        return toDTO(saved);
    }

    @Transactional
    public VoucherDTO deactivateVoucher(Long id) {
        VoucherJpaEntity entity = findById(id);
        entity.setActive(false);
        VoucherJpaEntity saved = voucherRepository.save(entity);
        log.debug("Deactivated voucher id={}", id);
        return toDTO(saved);
    }

    /**
     * Validates and applies a voucher within a single pessimistic-locked transaction.
     *
     * Fix 2: The @Transactional here ensures the PESSIMISTIC_WRITE lock acquired by
     * findByCodeForUpdate() is held for the entire method — through the usedCount check,
     * the increment, and the save — preventing concurrent duplicate applications.
     *
     * Fix 1: Accepts userId and orderId to enforce per-user limits and record usage.
     * Fix 6: Validates targetUserIds and applicableProductIds restrictions.
     */
    @Transactional
    public ApplyVoucherResponse validateAndApply(
            String code, BigDecimal orderAmount, Long userId, String orderId, List<Long> productIds) {

        // Acquire pessimistic write lock BEFORE any read of usedCount (Fix 2)
        VoucherJpaEntity entity = voucherRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new VoucherNotFoundException(code));

        // Check active
        if (!entity.isActive()) {
            throw new VoucherInactiveException(code);
        }

        // Check date range
        Instant now = Instant.now();
        if (entity.getStartDate() != null && now.isBefore(entity.getStartDate())) {
            throw new VoucherExpiredException(code);
        }
        if (entity.getEndDate() != null && now.isAfter(entity.getEndDate())) {
            throw new VoucherExpiredException(code);
        }

        // Check global usage limit (total uses across all users)
        if (entity.getUsageLimit() != null && entity.getUsedCount() >= entity.getUsageLimit()) {
            throw new VoucherUsageLimitException(code);
        }

        // Fix 6: Check targetUserIds restriction — if set, userId must be in the list
        if (entity.getTargetUserIds() != null && !entity.getTargetUserIds().isBlank()) {
            List<Long> allowedUsers = parseCsvLongs(entity.getTargetUserIds());
            if (!allowedUsers.contains(userId)) {
                throw new IllegalArgumentException(
                        "Voucher '" + code + "' is not applicable for this user");
            }
        }

        // Fix 6: Check applicableProductIds — if set, at least one product in the order must match
        if (entity.getApplicableProductIds() != null && !entity.getApplicableProductIds().isBlank()) {
            List<Long> allowedProducts = parseCsvLongs(entity.getApplicableProductIds());
            boolean hasOverlap = productIds != null
                    && productIds.stream().anyMatch(allowedProducts::contains);
            if (!hasOverlap) {
                throw new IllegalArgumentException(
                        "Voucher '" + code + "' is not applicable for any product in this order");
            }
        }

        // Fix 1: Check per-user usage limit
        if (entity.getUsageLimitPerUser() != null) {
            long userUsageCount = usageRecordRepository.countByVoucherIdAndUserId(entity.getId(), userId);
            if (userUsageCount >= entity.getUsageLimitPerUser()) {
                throw new VoucherUsageLimitException(
                        "Voucher usage limit per user exceeded for '" + code + "'");
            }
        }

        // Check minimum order amount
        if (entity.getMinOrderAmount() != null
                && orderAmount.compareTo(entity.getMinOrderAmount()) < 0) {
            throw new VoucherMinOrderException(code, entity.getMinOrderAmount());
        }

        // Calculate discount
        BigDecimal discountAmount = calculateDiscount(entity, orderAmount);

        // Increment usedCount under the held pessimistic lock
        entity.setUsedCount(entity.getUsedCount() + 1);
        voucherRepository.save(entity);

        // Fix 2: Flush immediately so the DB write happens within the lock scope,
        // before the transaction commits and the lock is released.
        entityManager.flush();

        // Fix 1: Record per-user usage for limit enforcement and idempotent release
        usageRecordRepository.save(new VoucherUsageRecord(entity.getId(), userId, orderId));

        BigDecimal finalAmount = orderAmount.subtract(discountAmount).max(BigDecimal.ZERO);
        log.debug("Applied voucher {} to order {} for user {}; discount={}",
                code, orderId, userId, discountAmount);

        return ApplyVoucherResponse.builder()
                .code(code)
                .discountAmount(discountAmount)
                .finalAmount(finalAmount)
                .message("Voucher applied successfully")
                .build();
    }

    /**
     * Releases a voucher when an order is cancelled or rolled back.
     *
     * Fix 3: Idempotent — looks up the usage record by orderId first.
     * If no record exists (already released or never applied), skips the decrement.
     * Prevents negative usedCount and double-release bugs.
     */
    @Transactional
    public void releaseVoucher(String code, String orderId) {
        // Find the usage record for this order — if absent, release is a no-op
        usageRecordRepository.findByOrderId(orderId).ifPresentOrElse(
            record -> {
                VoucherJpaEntity entity = findByCode(code);

                // Extra safety guard: never go below zero
                if (entity.getUsedCount() > 0) {
                    entity.setUsedCount(entity.getUsedCount() - 1);
                    voucherRepository.save(entity);
                    log.debug("Released voucher {} orderId={}; usedCount now={}",
                            code, orderId, entity.getUsedCount());
                } else {
                    log.warn("releaseVoucher: usedCount already 0 for code={} orderId={}", code, orderId);
                }

                // Delete the usage record to allow idempotent future calls
                usageRecordRepository.deleteByOrderId(orderId);
            },
            () -> log.warn("releaseVoucher: no usage record found for orderId={}; skipping (idempotent)", orderId)
        );
    }

    // --- private helpers ---

    private VoucherJpaEntity findById(Long id) {
        return voucherRepository.findById(id)
                .orElseThrow(() -> new VoucherNotFoundException(id));
    }

    private VoucherJpaEntity findByCode(String code) {
        return voucherRepository.findByCode(code)
                .orElseThrow(() -> new VoucherNotFoundException(code));
    }

    /**
     * Parses a CSV string of longs (e.g. "1,2,3") into a list.
     * Used for targetUserIds and applicableProductIds fields.
     */
    private List<Long> parseCsvLongs(String csv) {
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::parseLong)
                .collect(Collectors.toList());
    }

    private BigDecimal calculateDiscount(VoucherJpaEntity entity, BigDecimal orderAmount) {
        if (PERCENTAGE.equals(entity.getType())) {
            BigDecimal discount = orderAmount
                    .multiply(entity.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (entity.getMaxDiscountAmount() != null) {
                discount = discount.min(entity.getMaxDiscountAmount());
            }
            return discount;
        } else {
            // FIXED_AMOUNT: discount cannot exceed the order amount
            return entity.getDiscountValue().min(orderAmount);
        }
    }

    private VoucherDTO toDTO(VoucherJpaEntity e) {
        return VoucherDTO.builder()
                .id(e.getId())
                .code(e.getCode())
                .type(e.getType())
                .discountValue(e.getDiscountValue())
                .minOrderAmount(e.getMinOrderAmount())
                .maxDiscountAmount(e.getMaxDiscountAmount())
                .usageLimit(e.getUsageLimit())
                .usedCount(e.getUsedCount())
                .startDate(e.getStartDate())
                .endDate(e.getEndDate())
                .active(e.isActive())
                .description(e.getDescription())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .version(e.getVersion())
                .build();
    }

    private PageResponse<VoucherDTO> toPageResponse(Page<VoucherJpaEntity> page) {
        List<VoucherDTO> content = page.getContent().stream().map(this::toDTO).toList();
        return PageResponse.<VoucherDTO>builder()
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
