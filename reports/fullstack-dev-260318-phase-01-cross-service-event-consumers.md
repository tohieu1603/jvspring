# Phase Implementation Report

## Executed Phase
- Phase: cross-service-event-consumers-and-saga-compensation
- Plan: ad-hoc task (no plan directory)
- Status: completed

## Files Modified

### order-service
- `pom.xml` — added `spring-kafka` dependency
- `src/main/resources/application.yml` — added Kafka consumer config + `services.voucher-url`
- `domain/Order.java` — added `voucherCode` field (for saga compensation)
- `infrastructure/persistence/OrderRepository.java` — added `existsByUserIdAndProductIdAndStatusIn()` query
- `infrastructure/saga/OrderSagaOrchestrator.java` — injected `VoucherServiceClient`; added voucher release in `executeCancelOrderSaga()`
- `application/service/OrderApplicationService.java` — added `hasUserPurchasedProduct()` method
- `application/OrderController.java` — added `GET /api/orders/exists` endpoint

### order-service (new files)
- `infrastructure/client/VoucherServiceClient.java` — REST client calling `POST /api/vouchers/release`
- `infrastructure/event/PaymentEventConsumer.java` — `@KafkaListener` on `payment-events`; handles `PAYMENT_COMPLETED` and `PAYMENT_FAILED`

### cart-service
- `pom.xml` — added `spring-kafka` dependency
- `src/main/resources/application.yml` — added Kafka consumer config
- `infrastructure/persistence/CartItemRepository.java` — added `deleteByProductId()` bulk-delete
- `infrastructure/kafka/ProductEventConsumer.java` (new) — listens to `catalog-events`; cleans cart on `PRODUCT_DELETED` / `PRODUCT_STATUS_CHANGED` (INACTIVE/DELETED)

### wishlist-service
- `pom.xml` — added `spring-kafka` dependency
- `src/main/resources/application.yml` — merged Kafka consumer config into existing `spring:` block
- `infrastructure/kafka/ProductEventConsumer.java` (new) — listens to `catalog-events`; calls `wishlistRepository.deleteByProductId()` on product deletion/deactivation

### review-service
- `pom.xml` — added `spring-kafka` dependency
- `src/main/resources/application.yml` — added Kafka consumer config
- `infrastructure/kafka/ProductEventConsumer.java` (new) — listens to `catalog-events`; calls `reviewRepository.deactivateReviewsByProductId()` on product deletion/deactivation

## Tasks Completed
- [x] order-service: PaymentEventConsumer — PAYMENT_COMPLETED → CONFIRMED, PAYMENT_FAILED → CANCELLED (idempotent)
- [x] order-service: VoucherServiceClient — POST /api/vouchers/release
- [x] order-service: saga voucher release on cancellation (non-blocking)
- [x] order-service: GET /api/orders/exists?userId&productId endpoint
- [x] order-service: OrderRepository.existsByUserIdAndProductIdAndStatusIn()
- [x] order-service: Order.voucherCode field added for future voucher-order linkage
- [x] cart-service: ProductEventConsumer — bulk-deletes cart items on PRODUCT_DELETED / INACTIVE/DELETED status
- [x] cart-service: CartItemRepository.deleteByProductId() bulk query added
- [x] wishlist-service: ProductEventConsumer — removes wishlist entries on product deletion/deactivation
- [x] review-service: ProductEventConsumer — hides reviews (HIDDEN status) on product deletion/deactivation

## Tests Status
- Type check / compile (order-service): PASS — 0 non-gRPC errors
- Type check / compile (cart-service): PASS — 0 non-gRPC errors
- Type check / compile (wishlist-service): BUILD SUCCESS
- Type check / compile (review-service): BUILD SUCCESS
- Pre-existing gRPC stub errors in order-service and cart-service are unrelated to this task (missing generated proto classes)

## Issues Encountered
1. IDE diagnostics showing `log`/`@RequiredArgsConstructor` errors in wishlist-service are false positives — caused by NetBeans language server failing to initialize Lombok (`NoClassDefFoundError: lombok.javac.Javac`). `mvn compile` succeeds cleanly.
2. `VoucherServiceClient.releaseVoucher()` requires both `code` and `orderId`. Since the current `Order` entity had no voucher field, a `voucherCode` column was added. Until orders actually store the voucher code at creation time (future work), the release call will be a no-op for existing orders (null check guards it).
3. catalog-service publishes `productId` as `Long`; wishlist-service and review-service store it as `String` — consumers convert with `String.valueOf(rawId)`.

## Next Steps
- Wire voucher application into `OrderApplicationService.createOrder()` to populate `Order.voucherCode` when a voucher is used (currently the field is added but not populated at order creation)
- Consider adding a `deleteByProductId` Kafka consumer group offset monitoring for observability
- The `/api/orders/exists` endpoint has no authentication guard — consider restricting to internal service calls via a shared secret or service role header
