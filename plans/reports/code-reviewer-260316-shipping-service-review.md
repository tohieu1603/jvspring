# Code Review: shipping-service

**Date:** 2026-03-16
**Reviewer:** code-reviewer agent
**Scope:** Full codebase review — all 20 Java files + config

---

## Code Review Summary

### Scope
- Files reviewed: all 20 `.java` files + `application.yml` (main + test) + `pom.xml`
- Lines of code analyzed: ~700 LOC
- Review focus: full codebase, with special attention on state machine, ownership, security

### Overall Assessment
The service is structurally clean and follows platform conventions (ApiResponse, PageResponse, JWT filter pattern). However it has **critical logic bugs** in state-machine enforcement and ownership, a **hardcoded secret in version-controlled config**, and is missing nearly all meaningful tests.

---

## 🔴 Bug/Security Issues

### 1. No state-machine transition validation in `updateStatus`
**File:** `ShipmentApplicationService.java:92-107`

`updateStatus` calls `ShipmentStatus.valueOf(status)` only to validate that the string is a known enum value. It never checks whether the transition from the *current* status to the requested status is legal. An admin can do any of these right now with no error:

- `DELIVERED → IN_TRANSIT` (un-deliver a package)
- `RETURNED → PENDING` (reset to start)
- `FAILED → DELIVERED`
- `PENDING → DELIVERED` (skipping all intermediate steps)

`ShipmentStatus` has 7 states but zero transition rules. `InvalidShipmentStateException` exists but is **never thrown anywhere**.

**Impact:** Data integrity corruption. A delivered shipment can have its status rolled back. The `InvalidShipmentStateException` handler in `GlobalExceptionHandler.java:31-36` is dead code.

---

### 2. `markDelivered` does not check current status
**File:** `ShipmentApplicationService.java:134-142`

```java
public ShipmentDTO markDelivered(Long id) {
    ShipmentJpaEntity entity = findById(id);
    entity.setStatus(ShipmentStatus.DELIVERED.name());  // no guard
    entity.setActualDeliveryDate(Instant.now());
```

A `PENDING`, `FAILED`, or `RETURNED` shipment can be marked DELIVERED directly. There is no check that `entity.getStatus()` equals `OUT_FOR_DELIVERY` (or at minimum `IN_TRANSIT`) before proceeding. `actualDeliveryDate` will be set on logically incorrect states.

---

### 3. Hardcoded JWT secret committed to source control
**File:** `src/main/resources/application.yml:21` AND `src/test/resources/application.yml:21`

```yaml
jwt:
  secret: mySecretKeyForJWTTokenGenerationThatIsAtLeast256BitsLongForHS256Algorithm
```

The same literal secret appears in **both** `main` and `test` application.yml. Main config is used when running locally without overrides, meaning this secret is version-controlled. Any repo access = token forgery.

---

### 4. `GET /api/shipments/{id}` and `GET /api/shipments/order/{orderId}` expose any user's shipment data
**File:** `ShipmentController.java:47-55`, `SecurityConfig.java:38`

- `GET /api/shipments/{id}` — falls under `.anyRequest().authenticated()`. Any authenticated user can fetch any shipment by guessing an integer ID.
- `GET /api/shipments/order/{orderId}` — `.authenticated()` only. No check that the requesting user owns the order.

`getMyShipments` correctly passes `user.getUserId()` to filter by owner, but the other two single-record lookups have no ownership check at the service layer.

---

### 5. `GET /api/shipments/tracking/{trackingNumber}` is fully public
**File:** `SecurityConfig.java:31`

```java
.requestMatchers(HttpMethod.GET, "/api/shipments/tracking/**").permitAll()
```

`getShipmentByTracking` returns a full `ShipmentDTO` including `recipientName`, `recipientPhone`, `addressLine`, `city`, `userId`. Tracking lookup is a common UX pattern but should return a reduced public DTO — not the full entity including PII.

---

### 6. H2 console enabled and permitted in main config
**File:** `application.yml:10-12`, `SecurityConfig.java:29`

```yaml
h2:
  console:
    enabled: true
```
```java
.requestMatchers("/actuator/**", "/h2-console/**").permitAll()
```

H2 console is enabled and fully unauthenticated in the main application config. If this config is used in any non-local environment (CI, staging), the in-memory DB is exposed without auth. Should be `enabled: false` in main config; `true` only in a dev profile.

---

### 7. `CreateShipmentRequest.userId` is caller-supplied — privilege escalation risk
**File:** `CreateShipmentRequest.java:11-12`, `ShipmentApplicationService.java:48-49`

```java
@NotNull
private Long userId;
```

The `userId` to associate with a shipment is taken directly from the request body, not from the authenticated JWT principal. Even though this endpoint requires `ADMIN`, it means an admin could deliberately (or accidentally) create a shipment attributed to any user ID, and that user would then see it via `getMyShipments`. The intent is likely that `userId` should come from the request body because admins create shipments on behalf of users — but this is not documented and worth flagging.

---

## 🟡 Quality/Performance Issues

### 8. `findByUserId` has no index and returns an unbounded list
**File:** `ShipmentJpaRepository.java:16`, `ShipmentJpaEntity.java`

```java
List<ShipmentJpaEntity> findByUserId(Long userId);
```

- `userId` column has no `@Index` annotation. With a growing dataset, every call to `getMyShipments` does a full table scan.
- Returns `List<>` with no pagination. A user with hundreds of shipments will load all of them into memory.

---

### 9. `findByStatus` has no index
**File:** `ShipmentJpaRepository.java:18`, `ShipmentJpaEntity.java`

`status` column has no `@Index`. `listByStatus` is a paginated admin query, but the filter column is unindexed. For a table with many rows this will be a full scan on every page request.

---

### 10. `status` stored as raw `String` instead of enum
**File:** `ShipmentJpaEntity.java:37-38`

```java
@Column(nullable = false)
private String status;
```

`status` is a free-form string at the JPA layer. There is no `@Enumerated(EnumType.STRING)` enforcement; any string can be written to the DB directly via `setStatus(String)`. Using the `ShipmentStatus` enum type on the entity would catch invalid values at compile time and remove the need for manual `valueOf()` validation scattered across the service.

Same issue with `carrier` — stored as `String`, validated only at service entry points.

---

### 11. `assignTracking` does not validate shipment is in an assignable state
**File:** `ShipmentApplicationService.java:109-123`

Tracking can be overwritten on a `DELIVERED` or `RETURNED` shipment. No guard on current status.

---

### 12. `setEstimatedDelivery` does not validate the date is in the future
**File:** `ShipmentApplicationService.java:125-132`

Any past `Instant` is accepted as `estimatedDeliveryDate`. A date validator on `SetEstimatedDeliveryRequest` (e.g., `@Future`) would catch this at the request layer.

---

### 13. `toDTO` duplicated manually — should use Lombok or MapStruct
**File:** `ShipmentApplicationService.java:164-186`

20-field manual mapping with zero null safety. A missed field here (e.g., if a new field is added to the entity) silently produces an incomplete DTO. Platform uses Lombok elsewhere — `@Builder` on entity + `@Mapper` (MapStruct) or at minimum `@lombok.Value` on the DTO would be safer.

---

### 14. `country` field has redundant default assignment in two places
**File:** `ShipmentJpaEntity.java:56, 83, 103`

```java
private String country = "Vietnam";           // field init
// then in prePersist:
if (this.country == null) { this.country = "Vietnam"; }
// then in static factory:
e.country = "Vietnam";
```

Triple-assignment of the same default. The `prePersist` null-guard is unreachable because the field initializer already set it.

---

### 15. `InvalidShipmentStateException` is defined but never used
**File:** `exception/InvalidShipmentStateException.java`, `GlobalExceptionHandler.java:31-36`

See issue #1. Dead code — both the exception class and its handler.

---

## 🟢 Minor/Style Issues

### 16. Package name uses underscore
**File:** all files — package `com.example.shipping_service`

Java convention is `com.example.shippingservice` or `com.example.shipping.service`. Underscores in package names are non-standard.

### 17. Mixed Lombok usage
**File:** `ShipmentApplicationService.java` uses `LoggerFactory.getLogger` manually; controller uses `@Slf4j`. Apply `@Slf4j` consistently.

### 18. `@Repository` on `ShipmentJpaRepository` is redundant
**File:** `ShipmentJpaRepository.java:11`

Spring Data JPA interfaces are auto-detected without `@Repository`. The annotation is harmless but redundant.

### 19. Test `application.yml` is identical to main `application.yml`
**File:** `src/test/resources/application.yml`

Byte-for-byte copy. No test-specific overrides (e.g., different DB name, test JWT secret). If main config changes, test config drifts silently.

### 20. `@PreAuthorize` and `SecurityConfig` rule duplication
**File:** `ShipmentController.java:39,71,80,89,98`, `SecurityConfig.java:33-36`

Admin-only rules are declared in both `@PreAuthorize("hasRole('ADMIN')")` on each method AND in `SecurityConfig` URL matchers. Double enforcement is fine for defense-in-depth, but if one layer is updated without the other, behavior diverges silently. A comment noting the intentional duplication would help.

---

## Test Coverage

| Test file | Type | Coverage |
|---|---|---|
| `ShippingServiceApplicationTests.java` | Context load only | ~0% business logic |

**Missing tests (critical):**
- State machine transition validation (once implemented)
- `markDelivered` pre-condition check
- Ownership enforcement on `GET /{id}` and `GET /order/{orderId}`
- `updateStatus` with invalid enum value → 400
- `createShipment` duplicate order → 409
- `listByStatus` pagination behavior
- `getMyShipments` returns only caller's shipments

---

## Positive Observations

- `ApiResponse<T>` and `PageResponse<T>` used consistently — matches platform standard.
- `@Transactional(readOnly = true)` correctly applied to all read methods.
- `@Version` optimistic locking on entity — good for concurrent status updates.
- `GlobalExceptionHandler` covers all expected exception types plus a generic catch-all.
- Static factory `ShipmentJpaEntity.create(...)` prevents partially-constructed entities.
- `@PrePersist` / `@PreUpdate` for audit timestamps is clean.
- Unique constraint on `orderId` at both DB and application layer.

---

## Recommended Actions (Priority Order)

1. **[Critical]** Implement state-machine transition rules in `ShipmentStatus` (e.g., `canTransitionTo(ShipmentStatus next)`) and enforce in `updateStatus` and `markDelivered`.
2. **[Critical]** Rotate and externalize the JWT secret. Remove from `application.yml`; inject via environment variable (`JWT_SECRET`). Disable H2 console in main config.
3. **[Critical]** Add ownership check to `GET /api/shipments/{id}` and `GET /api/shipments/order/{orderId}` — either compare `entity.getUserId()` to `principal.getUserId()` (with admin bypass), or require ADMIN for those endpoints.
4. **[High]** Reduce `GET /api/shipments/tracking/{trackingNumber}` response to a public tracking DTO (status, estimatedDelivery, carrier — no PII).
5. **[High]** Add `@Index` on `userId` and `status` columns in `ShipmentJpaEntity`.
6. **[High]** Replace `String status` / `String carrier` in entity with `@Enumerated(EnumType.STRING)` typed fields.
7. **[High]** Paginate `findByUserId` — replace `List<>` return with `Page<>`.
8. **[High]** Write unit tests for service layer (state transitions, ownership, validation) and at least one integration test per write endpoint.
9. **[Medium]** Add `@Future` validation to `SetEstimatedDeliveryRequest.estimatedDeliveryDate`.
10. **[Low]** Remove redundant `@Repository`, triple-default on `country`, and standardize Lombok `@Slf4j` usage.

---

## Unresolved Questions

1. Is `CreateShipmentRequest.userId` intentionally caller-supplied (admin creates on behalf of user), or should it be derived from the authenticated principal or a linked order-service lookup? The current design allows an admin to mis-attribute a shipment.
2. What is the authoritative state-machine diagram? The `ShipmentStatus` enum has `FAILED` and `RETURNED` but there are no rules defined anywhere — is `FAILED → RETURNED` valid? `RETURNED → PENDING` (re-attempt)?
3. Is the H2 in-memory DB intentional for production, or is there a PostgreSQL profile that is not shown here? The `postgresql` driver is in `pom.xml` but there is no production `application.yml` profile.
