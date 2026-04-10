package com.example.flash_sale_service.service;

import com.example.flash_sale_service.dto.AvailabilityResponse;
import com.example.flash_sale_service.dto.CreateFlashSaleRequest;
import com.example.flash_sale_service.dto.FlashSaleDTO;
import com.example.flash_sale_service.dto.ParticipateResponse;
import com.example.flash_sale_service.exception.FlashSaleFullException;
import com.example.flash_sale_service.exception.FlashSaleNotActiveException;
import com.example.flash_sale_service.exception.FlashSaleNotFoundException;
import com.example.flash_sale_service.exception.InvalidFlashSaleStateException;
import com.example.flash_sale_service.entity.FlashSaleJpaEntity;
import com.example.flash_sale_service.repository.FlashSaleJpaRepository;
import com.example.flash_sale_service.entity.FlashSaleParticipation;
import com.example.flash_sale_service.repository.FlashSaleParticipationRepository;
import com.microservices.common.dto.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class FlashSaleApplicationService {

    private static final Logger log = LoggerFactory.getLogger(FlashSaleApplicationService.class);

    private static final String STATUS_SCHEDULED = "SCHEDULED";
    private static final String STATUS_ACTIVE    = "ACTIVE";
    private static final String STATUS_ENDED     = "ENDED";
    private static final String STATUS_CANCELLED = "CANCELLED";

    /** Minimum allowed sale duration in minutes (Fix #6). */
    private static final long MIN_SALE_DURATION_MINUTES = 5;

    private static final String REDIS_SLOTS_KEY_PREFIX = "flash_sale:slots:";

    private final FlashSaleJpaRepository repository;
    private final FlashSaleParticipationRepository participationRepository;
    private final StringRedisTemplate redisTemplate;
    private final RestTemplate restTemplate;

    /**
     * Optional URL for the catalog service used to validate product existence (Fix #3).
     * If blank, product validation is skipped with a warning.
     */
    @Value("${catalog.service.url:}")
    private String catalogServiceUrl;

    public FlashSaleApplicationService(FlashSaleJpaRepository repository,
                                       FlashSaleParticipationRepository participationRepository,
                                       StringRedisTemplate redisTemplate,
                                       RestTemplate restTemplate) {
        this.repository = repository;
        this.participationRepository = participationRepository;
        this.redisTemplate = redisTemplate;
        this.restTemplate = restTemplate;
    }

    // -------------------------------------------------------------------------
    // createSale
    // -------------------------------------------------------------------------

    @Transactional
    public FlashSaleDTO createSale(CreateFlashSaleRequest req) {
        // Fix #5: endTime must be after startTime
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }

        // Fix #6: minimum sale duration of 5 minutes
        long durationMinutes = Duration.between(req.getStartTime(), req.getEndTime()).toMinutes();
        if (durationMinutes < MIN_SALE_DURATION_MINUTES) {
            throw new IllegalArgumentException(
                    "Sale duration must be at least " + MIN_SALE_DURATION_MINUTES + " minutes, got " + durationMinutes);
        }

        if (req.getSalePrice().compareTo(req.getOriginalPrice()) >= 0) {
            throw new IllegalArgumentException("salePrice must be less than originalPrice");
        }

        // Fix #3: validate product existence via catalog service when URL is configured
        validateProductExists(req.getProductId());

        FlashSaleJpaEntity entity = new FlashSaleJpaEntity();
        entity.setProductId(req.getProductId());
        entity.setProductName(req.getProductName());
        entity.setOriginalPrice(req.getOriginalPrice());
        entity.setSalePrice(req.getSalePrice());
        entity.setTotalSlots(req.getTotalSlots());
        entity.setReservedSlots(0);
        entity.setMaxPerUser(req.getMaxPerUser());
        entity.setStartTime(req.getStartTime());
        entity.setEndTime(req.getEndTime());
        entity.setStatus(STATUS_SCHEDULED);
        entity.setDescription(req.getDescription());

        FlashSaleJpaEntity saved = repository.save(entity);
        log.debug("Created flash sale id={} productId={}", saved.getId(), saved.getProductId());
        return toDTO(saved);
    }

    // -------------------------------------------------------------------------
    // getSale / list
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public FlashSaleDTO getSale(Long id) {
        return toDTO(findById(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<FlashSaleDTO> listActiveSales(int page, int size) {
        Page<FlashSaleJpaEntity> pageResult = repository.findActiveSales(
                Instant.now(), PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    @Transactional(readOnly = true)
    public PageResponse<FlashSaleDTO> listAllSales(int page, int size) {
        Page<FlashSaleJpaEntity> pageResult = repository.findAll(PageRequest.of(page, size));
        return toPageResponse(pageResult);
    }

    // -------------------------------------------------------------------------
    // State transitions
    // -------------------------------------------------------------------------

    @Transactional
    public FlashSaleDTO activateSale(Long id) {
        FlashSaleJpaEntity entity = findById(id);
        if (!STATUS_SCHEDULED.equals(entity.getStatus())) {
            throw new InvalidFlashSaleStateException(
                    "Cannot activate sale id=" + id + " with status=" + entity.getStatus()
                    + ". Expected SCHEDULED.");
        }
        entity.setStatus(STATUS_ACTIVE);
        FlashSaleJpaEntity saved = repository.save(entity);
        log.debug("Activated flash sale id={}", id);
        return toDTO(saved);
    }

    @Transactional
    public FlashSaleDTO endSale(Long id) {
        FlashSaleJpaEntity entity = findById(id);
        if (!STATUS_ACTIVE.equals(entity.getStatus())) {
            throw new InvalidFlashSaleStateException(
                    "Cannot end sale id=" + id + " with status=" + entity.getStatus()
                    + ". Expected ACTIVE.");
        }
        entity.setStatus(STATUS_ENDED);
        FlashSaleJpaEntity saved = repository.save(entity);
        log.debug("Ended flash sale id={}", id);
        return toDTO(saved);
    }

    @Transactional
    public FlashSaleDTO cancelSale(Long id) {
        FlashSaleJpaEntity entity = findById(id);
        if (STATUS_ENDED.equals(entity.getStatus())) {
            throw new InvalidFlashSaleStateException(
                    "Cannot cancel sale id=" + id + " that is already ENDED.");
        }
        entity.setStatus(STATUS_CANCELLED);
        FlashSaleJpaEntity saved = repository.save(entity);
        log.debug("Cancelled flash sale id={}", id);
        return toDTO(saved);
    }

    // -------------------------------------------------------------------------
    // participate  (Fixes #1, #2, #7, #8)
    // -------------------------------------------------------------------------

    @Transactional
    public ParticipateResponse participate(Long id, Long userId) {
        // Quick pre-check (non-locked): reject obviously invalid state before touching Redis
        FlashSaleJpaEntity snapshot = findById(id);
        Instant now = Instant.now();
        assertSaleActive(snapshot, id, now);

        // Fix #8: check per-user quota before attempting Redis decrement
        int alreadyClaimed = participationRepository.sumQuantityBySaleIdAndUserId(id, userId);
        if (alreadyClaimed >= snapshot.getMaxPerUser()) {
            throw new FlashSaleFullException(id,
                    "User " + userId + " has already reached the maximum of "
                    + snapshot.getMaxPerUser() + " participation(s) for sale " + id);
        }

        String key = REDIS_SLOTS_KEY_PREFIX + id;

        // Initialize Redis counter with totalSlots if absent (only on first call)
        redisTemplate.opsForValue().setIfAbsent(key, String.valueOf(snapshot.getTotalSlots()));

        // Atomic DECR in Redis — fast path for slot reservation
        Long remaining = redisTemplate.opsForValue().decrement(key);

        if (remaining == null || remaining < 0) {
            // Fix #2: rollback Redis counter on failed reservation
            if (remaining != null) {
                redisTemplate.opsForValue().increment(key);
            }
            throw new FlashSaleFullException(id);
        }

        // Fix #1 & #7: re-fetch with pessimistic write lock to safely update DB counter
        FlashSaleJpaEntity locked = repository.findByIdWithLock(id)
                .orElseThrow(() -> new FlashSaleNotFoundException(id));

        // Fix #7: re-check timing after lock acquisition — sale may have expired in the gap
        Instant nowAfterLock = Instant.now();
        if (!STATUS_ACTIVE.equals(locked.getStatus())
                || nowAfterLock.isBefore(locked.getStartTime())
                || nowAfterLock.isAfter(locked.getEndTime())) {
            // Fix #2: rollback Redis counter since DB update will not proceed
            redisTemplate.opsForValue().increment(key);
            throw new FlashSaleNotActiveException(id);
        }

        // Fix #1: update DB counter under the pessimistic lock — safe from concurrent writes
        locked.setReservedSlots(locked.getReservedSlots() + 1);
        repository.save(locked);

        // Fix #8: record this user's participation
        FlashSaleParticipation participation = new FlashSaleParticipation();
        participation.setSaleId(id);
        participation.setUserId(userId);
        participation.setQuantity(1);
        participationRepository.save(participation);

        log.debug("User {} participated in flash sale {}; remainingSlots={}", userId, id, remaining);

        return ParticipateResponse.builder()
                .saleId(id)
                .userId(userId)
                .success(true)
                .remainingSlots(remaining.intValue())
                .message("Successfully joined flash sale")
                .build();
    }

    // -------------------------------------------------------------------------
    // checkAvailability  (Fix #4)
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(Long id) {
        FlashSaleJpaEntity entity = findById(id);
        Instant now = Instant.now();

        String key = REDIS_SLOTS_KEY_PREFIX + id;
        String redisValue = redisTemplate.opsForValue().get(key);

        int remaining;
        if (redisValue != null) {
            remaining = Math.max(0, Integer.parseInt(redisValue));
        } else {
            remaining = Math.max(0, entity.getTotalSlots() - entity.getReservedSlots());
        }

        // Fix #4: determine availability considering both status AND time window
        boolean statusActive = STATUS_ACTIVE.equals(entity.getStatus());
        boolean withinWindow = !now.isBefore(entity.getStartTime()) && !now.isAfter(entity.getEndTime());
        boolean available = remaining > 0 && statusActive && withinWindow;

        String reason = null;
        if (!available) {
            if (!statusActive) {
                reason = "Sale is not active (status=" + entity.getStatus() + ")";
            } else if (!withinWindow) {
                reason = now.isBefore(entity.getStartTime())
                        ? "Sale has not started yet"
                        : "Sale has ended";
            } else {
                reason = "No slots remaining";
            }
        }

        return AvailabilityResponse.builder()
                .saleId(id)
                .totalSlots(entity.getTotalSlots())
                .reservedSlots(entity.getReservedSlots())
                .remainingSlots(remaining)
                .available(available)
                .reason(reason)
                .build();
    }

    // -------------------------------------------------------------------------
    // Fix #2: on-startup Redis/DB counter sync
    // -------------------------------------------------------------------------

    /**
     * On startup, sync Redis slot counters with DB reservedSlots for all ACTIVE sales.
     * This recovers from Redis data loss or service restarts mid-sale.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void syncRedisCountersOnStartup() {
        log.info("Syncing Redis slot counters with DB on startup...");
        List<FlashSaleJpaEntity> activeSales = repository.findActiveSales(
                Instant.now(), PageRequest.of(0, Integer.MAX_VALUE)).getContent();
        for (FlashSaleJpaEntity sale : activeSales) {
            String key = REDIS_SLOTS_KEY_PREFIX + sale.getId();
            int availableSlots = sale.getTotalSlots() - sale.getReservedSlots();
            // setIfAbsent: only write if key doesn't exist; avoids overwriting live counter
            Boolean wasAbsent = redisTemplate.opsForValue().setIfAbsent(key, String.valueOf(availableSlots));
            if (Boolean.TRUE.equals(wasAbsent)) {
                log.info("Restored Redis counter for sale id={} to {}", sale.getId(), availableSlots);
            }
        }
        log.info("Redis counter sync complete for {} active sale(s)", activeSales.size());
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /** Validates the sale is ACTIVE and the current time is within the sale window. */
    private void assertSaleActive(FlashSaleJpaEntity entity, Long id, Instant now) {
        if (!STATUS_ACTIVE.equals(entity.getStatus())
                || now.isBefore(entity.getStartTime())
                || now.isAfter(entity.getEndTime())) {
            throw new FlashSaleNotActiveException(id);
        }
    }

    /**
     * Fix #3: checks product existence by calling the catalog service.
     * If the URL is not configured or the service is unavailable, logs a warning and continues.
     */
    private void validateProductExists(String productId) {
        if (catalogServiceUrl == null || catalogServiceUrl.isBlank()) {
            log.warn("catalog.service.url not configured — skipping product existence check for productId={}", productId);
            return;
        }
        try {
            String url = catalogServiceUrl + "/api/products/" + productId;
            restTemplate.headForHeaders(url);
            log.debug("Product existence confirmed for productId={}", productId);
        } catch (RestClientException e) {
            // Service unavailable or product not found: allow creation but warn
            log.warn("Could not validate product existence for productId={} (catalog service error: {}). Proceeding anyway.",
                    productId, e.getMessage());
        }
    }

    private FlashSaleJpaEntity findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new FlashSaleNotFoundException(id));
    }

    private FlashSaleDTO toDTO(FlashSaleJpaEntity e) {
        return FlashSaleDTO.builder()
                .id(e.getId())
                .productId(e.getProductId())
                .productName(e.getProductName())
                .originalPrice(e.getOriginalPrice())
                .salePrice(e.getSalePrice())
                .totalSlots(e.getTotalSlots())
                .reservedSlots(e.getReservedSlots())
                .maxPerUser(e.getMaxPerUser())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .status(e.getStatus())
                .description(e.getDescription())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .version(e.getVersion())
                .build();
    }

    private PageResponse<FlashSaleDTO> toPageResponse(Page<FlashSaleJpaEntity> page) {
        List<FlashSaleDTO> content = page.getContent().stream().map(this::toDTO).toList();
        return PageResponse.<FlashSaleDTO>builder()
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
