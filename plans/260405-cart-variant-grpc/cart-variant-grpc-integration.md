# Cart Variant + gRPC Integration Plan

**Date:** 2026-04-05
**Status:** Ready for implementation

## Summary

Add variant-level cart items (replacing product-only) and replace the dead REST `ProductServiceClient` with a gRPC call to catalog-service. Two services touched: catalog-service (new gRPC server) and cart-service (schema change + new gRPC client).

---

## Current State Analysis

### cart-service
- `CartItem` entity: stores `productId`, `productName`, `unitPrice`, `quantity` -- no variant info
- Unique constraint: `(userId, productId)` -- means one line per product, no variant distinction
- `ProductServiceClient`: REST client calling `http://localhost:8083/api/products/{id}` -- this was product-service, now merged into catalog-service which has no `/api/products/{id}` endpoint returning the expected format
- `CartItemRepository`: queries keyed on `(userId, productId)` -- must change to `(userId, variantId)`
- gRPC already set up: `pom.xml` has `grpc-client-spring-boot-starter`, `grpc-server-spring-boot-starter`, protobuf plugin, proto file for cart-service server side
- `application.yml`: `grpc.server.port: 9085`, but no gRPC client config yet

### catalog-service
- `Variant` domain: id, productId, sku, price, cost, salePrice, image, weight, status, quantity, attrs
- `VariantDTO`: id, prodId, sku, price, salePrice, cost, qty, img, weight, status, attrs
- `VariantAttrDTO`: attrId, attrCode, attrName, valId, val
- `GetVariantHandler`: looks up by variantId or sku, returns VariantDTO via `VariantMapper`
- `ProductController` exists with product lookup
- **No gRPC setup** in catalog-service pom.xml -- needs adding
- **No proto files** in catalog-service

### Reference pattern (order-service -> cart-service gRPC)
- Proto at `src/main/proto/cart_service.proto`
- Client uses `@GrpcClient("cart-service") Channel channel` constructor injection
- Blocking stub pattern
- `net.devh` spring boot starter

---

## Implementation Plan

### Phase 1: catalog-service -- Add gRPC Server

#### 1.1 Add gRPC dependencies to `catalog-service/pom.xml`

Add to `<dependencies>`:
```xml
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-protobuf</artifactId>
    <version>1.63.0</version>
</dependency>
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-stub</artifactId>
    <version>1.63.0</version>
</dependency>
<dependency>
    <groupId>io.grpc</groupId>
    <artifactId>grpc-netty-shaded</artifactId>
    <version>1.63.0</version>
</dependency>
<dependency>
    <groupId>net.devh</groupId>
    <artifactId>grpc-server-spring-boot-starter</artifactId>
    <version>3.1.0.RELEASE</version>
</dependency>
<dependency>
    <groupId>javax.annotation</groupId>
    <artifactId>javax.annotation-api</artifactId>
    <version>1.3.2</version>
</dependency>
```

Add to `<build>`:
```xml
<extensions>
    <extension>
        <groupId>kr.motd.maven</groupId>
        <artifactId>os-maven-plugin</artifactId>
        <version>1.7.1</version>
    </extension>
</extensions>
```

Add protobuf plugin (same config as cart-service).

#### 1.2 Create proto file `catalog-service/src/main/proto/catalog_service.proto`

```protobuf
syntax = "proto3";
package catalog;
option java_package = "com.example.catalog_service.grpc";
option java_multiple_files = true;

service CatalogGrpcService {
  rpc GetVariant (GetVariantRequest) returns (VariantResponse);
  rpc GetProduct (GetProductRequest) returns (ProductResponse);
}

message GetVariantRequest {
  int64 variant_id = 1;
}

message VariantResponse {
  int64 id = 1;
  int64 product_id = 2;
  string product_name = 3;
  string sku = 4;
  double price = 5;
  double sale_price = 6;
  int32 qty = 7;
  string img = 8;
  string status = 9;
  repeated VariantAttr attrs = 10;
}

message VariantAttr {
  string attr_name = 1;
  string val = 2;
}

message GetProductRequest {
  int64 product_id = 1;
}

message ProductResponse {
  int64 id = 1;
  string name = 2;
  string status = 3;
}
```

Design notes:
- `product_name` included in VariantResponse so cart-service doesn't need a second call
- `price` and `sale_price` as doubles (matches existing proto patterns in the project)
- `attrs` flattened to display pairs (name+val) -- cart doesn't need attrId/valId
- `GetProduct` kept minimal -- only used for validation fallback

#### 1.3 Implement `CatalogGrpcServiceImpl` in catalog-service

**File:** `catalog-service/src/main/java/com/example/catalog_service/infrastructure/grpc/CatalogGrpcServiceImpl.java`

```java
@GrpcService
public class CatalogGrpcServiceImpl extends CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase {

    private final GetVariantHandler getVariantHandler;
    private final GetProductHandler getProductHandler;

    // GetVariant: lookup variant by ID, map to VariantResponse
    //   - include product name from product lookup
    //   - throw NOT_FOUND if variant doesn't exist

    // GetProduct: lookup product by ID, map to ProductResponse
    //   - throw NOT_FOUND if product doesn't exist
}
```

Key logic:
- Use existing `GetVariantHandler.handle(query)` which returns `VariantDTO`
- For `product_name`: need to call `GetProductHandler` to get the product name (VariantDTO has `prodId` but not product name)
- Map `VariantDTO` fields to proto response
- Map attrs list: `attrName` + `val`
- On exception: `responseObserver.onError(Status.NOT_FOUND.withDescription(...).asRuntimeException())`

#### 1.4 Add gRPC server port to `catalog-service/src/main/resources/application.yml`

```yaml
grpc:
  server:
    port: 9083
```

---

### Phase 2: cart-service -- Schema & Entity Changes

#### 2.1 Update `CartItem` entity

**File:** `cart-service/src/main/java/com/example/cart_service/domain/CartItem.java`

Add fields:
```java
@Column(name = "variant_id", nullable = false)
private Long variantId;

@Column(name = "variant_sku")
private String variantSku;

@Column(name = "variant_image")
private String variantImage;
```

Change unique constraint:
```java
@Table(name = "cart_items",
       uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "variant_id"}))
```

Keep `productId` and `productName` -- still needed for display and product-level operations.

`unitPrice` stays -- will be populated from variant's effective price (salePrice if lower, else price).

#### 2.2 Update `CartItemRepository`

**File:** `cart-service/src/main/java/com/example/cart_service/infrastructure/persistence/CartItemRepository.java`

Add variant-based queries (mirror the existing productId ones):
```java
Optional<CartItem> findByUserIdAndVariantId(Long userId, Long variantId);

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT c FROM CartItem c WHERE c.userId = :userId AND c.variantId = :variantId")
Optional<CartItem> findByUserIdAndVariantIdWithLock(Long userId, Long variantId);

@Modifying
@Query("DELETE FROM CartItem c WHERE c.userId = :userId AND c.variantId = :variantId")
void deleteByUserIdAndVariantId(Long userId, Long variantId);
```

Keep the old `productId` queries for backward compat during transition (cleanup, bulk delete by product).

#### 2.3 Update `cart_service.proto` (cart's own gRPC server)

**File:** `cart-service/src/main/proto/cart_service.proto`

Add variant fields to CartItem message:
```protobuf
message CartItem {
  int64 product_id = 1;
  string product_name = 2;
  int32 quantity = 3;
  double unit_price = 4;
  int64 variant_id = 5;
  string variant_sku = 6;
  string variant_image = 7;
}
```

This is backward compatible (new fields with new numbers).

---

### Phase 3: cart-service -- DTOs & Request/Response

#### 3.1 Update `AddToCartRequest`

**File:** `cart-service/src/main/java/com/example/cart_service/application/dto/AddToCartRequest.java`

Add:
```java
@NotNull(message = "Variant ID is required")
private Long variantId;
```

Keep `productId` as optional (can be derived from variant lookup, but useful for client-side convenience). OR remove it entirely since variantId is sufficient -- the gRPC call returns productId.

**Decision:** Remove `productId` from request. The variant lookup returns everything needed. Simpler API.

#### 3.2 Update `CartItemDTO`

**File:** `cart-service/src/main/java/com/example/cart_service/application/dto/CartItemDTO.java`

Add:
```java
private Long variantId;
private String variantSku;
private String variantImage;
private Map<String, String> variantAttrs;  // e.g. {"Color": "Black", "Storage": "256GB"}
```

Note: `variantAttrs` is NOT stored in DB -- populated at read time from gRPC call (or cached). This avoids schema bloat. However, for performance, we should store it as JSON in CartItem or skip it entirely and only show on getCart.

**Decision:** Do NOT store attrs in DB. Populate `variantAttrs` in `buildCartFromDb()` by calling gRPC. If catalog-service is down, return empty map (graceful degradation, same pattern as existing product validation).

#### 3.3 Update `ProductDTO` (cart-service internal)

**File:** `cart-service/src/main/java/com/example/cart_service/application/dto/ProductDTO.java`

Rename to `CatalogVariantDTO` or repurpose. Since we're replacing the REST client entirely, repurpose this DTO to hold the gRPC response data:

```java
@Data @Builder
public class CatalogVariantDTO {
    private Long variantId;
    private Long productId;
    private String productName;
    private String sku;
    private BigDecimal price;
    private BigDecimal salePrice;
    private int qty;
    private String img;
    private String status;
    private Map<String, String> attrs;

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public BigDecimal getEffectivePrice() {
        if (salePrice != null && price != null && salePrice.compareTo(price) < 0) {
            return salePrice;
        }
        return price;
    }
}
```

---

### Phase 4: cart-service -- gRPC Client for Catalog

#### 4.1 Copy proto to cart-service

**File:** `cart-service/src/main/proto/catalog_service.proto`

Same content as catalog-service proto (Phase 1.2). This generates the client stubs.

#### 4.2 Create `CatalogGrpcClient`

**File:** `cart-service/src/main/java/com/example/cart_service/infrastructure/client/CatalogGrpcClient.java`

```java
@Component
@Slf4j
public class CatalogGrpcClient {

    private final CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stub;

    public CatalogGrpcClient(@GrpcClient("catalog-service") Channel channel) {
        this.stub = CatalogGrpcServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Get variant details. Throws ProductNotFoundException if not found,
     * ServiceUnavailableException if catalog-service is down.
     */
    public CatalogVariantDTO getVariant(Long variantId) {
        // Build GetVariantRequest, call stub.getVariant()
        // Map VariantResponse -> CatalogVariantDTO
        // Catch StatusRuntimeException: NOT_FOUND -> ProductNotFoundException
        //                               other -> ServiceUnavailableException
    }

    /**
     * Try get variant -- returns Optional.empty() on service failure,
     * Optional(inactive DTO) on NOT_FOUND. Same pattern as old tryGetProduct.
     */
    public Optional<CatalogVariantDTO> tryGetVariant(Long variantId) {
        // Same graceful-degradation pattern as ProductServiceClient.tryGetProduct
    }
}
```

#### 4.3 Add gRPC client config to `cart-service/src/main/resources/application.yml`

```yaml
grpc:
  server:
    port: 9085
  client:
    catalog-service:
      address: static://localhost:9083
      negotiation-type: plaintext
```

#### 4.4 Delete `ProductServiceClient.java`

Remove `cart-service/src/main/java/com/example/cart_service/infrastructure/client/ProductServiceClient.java`

Also remove `services.product-url` from `application.yml`.

---

### Phase 5: cart-service -- Update Business Logic

#### 5.1 Update `CartApplicationService`

**File:** `cart-service/src/main/java/com/example/cart_service/application/service/CartApplicationService.java`

**Replace dependency:**
```java
// OLD
private final ProductServiceClient productServiceClient;
// NEW
private final CatalogGrpcClient catalogGrpcClient;
```

**Update `addToCart()`:**
```java
// 1. Validate variant exists and is active
CatalogVariantDTO variant = catalogGrpcClient.getVariant(request.getVariantId());
if (!variant.isActive()) {
    throw new ProductNotFoundException(request.getVariantId());
}

// 2. Inventory check: use variantId instead of productId
Boolean inStock = inventoryServiceClient.hasStock(variant.getVariantId());
// ... same pattern

// 3. Find existing by (userId, variantId) instead of (userId, productId)
var existingItem = cartItemRepository.findByUserIdAndVariantIdWithLock(
    userId, request.getVariantId());

// 4. Build new CartItem with variant fields
CartItem newItem = CartItem.builder()
    .userId(userId)
    .productId(variant.getProductId())
    .productName(variant.getProductName())
    .variantId(variant.getVariantId())
    .variantSku(variant.getSku())
    .variantImage(variant.getImg())
    .unitPrice(variant.getEffectivePrice())
    .quantity(request.getQuantity())
    .build();
```

**Update `updateCartItem()`:**
- Change method signature: `updateCartItem(Long userId, Long variantId, ...)` instead of productId
- Use `findByUserIdAndVariantIdWithLock`

**Update `removeFromCart()`:**
- Change to `removeFromCart(Long userId, Long variantId)`
- Use `findByUserIdAndVariantId`, `deleteByUserIdAndVariantId`

**Update `buildCartFromDb()`:**
- Call `catalogGrpcClient.tryGetVariant(item.getVariantId())` instead of `tryGetProduct`
- Check variant status instead of product active flag
- Populate `variantAttrs` in `toCartItemDTO` from the gRPC response

**Update `cleanupInvalidItems()`:**
- Use `tryGetVariant` instead of `tryGetProduct`
- Delete by variantId

**Update `toCartItemDTO()`:**
```java
private CartItemDTO toCartItemDTO(CartItem item, Map<String, String> attrs) {
    return CartItemDTO.builder()
        .id(item.getId())
        .productId(item.getProductId())
        .productName(item.getProductName())
        .variantId(item.getVariantId())
        .variantSku(item.getVariantSku())
        .variantImage(item.getVariantImage())
        .variantAttrs(attrs)
        .unitPrice(item.getUnitPrice())
        .quantity(item.getQuantity())
        .subtotal(item.getSubtotal())
        .addedAt(item.getCreatedAt())
        .build();
}
```

#### 5.2 Update REST Controller

**File:** Check `CartController` -- update endpoints:
- `PUT /cart/items/{productId}` -> `PUT /cart/items/{variantId}`
- `DELETE /cart/items/{productId}` -> `DELETE /cart/items/{variantId}`

#### 5.3 Update cart-service's own gRPC server (if it has one)

Check if `CartGrpcServiceImpl` exists in cart-service. Based on grep, it does not exist yet (only the proto). If order-service calls cart-service via gRPC, the server impl needs to include variant fields in the response. This is a separate concern but the proto update (Phase 2.3) covers the schema.

---

## File Change Summary

### catalog-service (NEW files)
| File | Action |
|------|--------|
| `pom.xml` | Add gRPC + protobuf deps & plugin |
| `src/main/proto/catalog_service.proto` | CREATE |
| `src/main/java/.../infrastructure/grpc/CatalogGrpcServiceImpl.java` | CREATE |
| `src/main/resources/application.yml` | Add `grpc.server.port: 9083` |

### cart-service (MODIFY + NEW)
| File | Action |
|------|--------|
| `domain/CartItem.java` | ADD variantId, variantSku, variantImage; change unique constraint |
| `infrastructure/persistence/CartItemRepository.java` | ADD variant-based queries |
| `application/dto/AddToCartRequest.java` | ADD variantId (required), make productId optional/remove |
| `application/dto/CartItemDTO.java` | ADD variantId, variantSku, variantImage, variantAttrs |
| `application/dto/ProductDTO.java` | RENAME to CatalogVariantDTO, restructure |
| `application/service/CartApplicationService.java` | REWRITE service calls from REST to gRPC, variant-based keys |
| `infrastructure/client/CatalogGrpcClient.java` | CREATE |
| `infrastructure/client/ProductServiceClient.java` | DELETE |
| `src/main/proto/catalog_service.proto` | CREATE (copy from catalog-service) |
| `src/main/proto/cart_service.proto` | ADD variant fields to CartItem message |
| `src/main/resources/application.yml` | ADD grpc.client config, REMOVE services.product-url |

---

## Execution Order

```
Phase 1 (catalog-service gRPC server)  -- independent, do first
  1.1 pom.xml deps
  1.2 proto file
  1.3 GrpcServiceImpl
  1.4 application.yml

Phase 2 (cart-service schema)          -- can parallel with Phase 1
  2.1 CartItem entity
  2.2 CartItemRepository
  2.3 cart_service.proto update

Phase 3 (cart-service DTOs)            -- after Phase 2
  3.1 AddToCartRequest
  3.2 CartItemDTO
  3.3 CatalogVariantDTO

Phase 4 (cart-service gRPC client)     -- after Phase 1 proto
  4.1 Copy proto
  4.2 CatalogGrpcClient
  4.3 application.yml
  4.4 Delete ProductServiceClient

Phase 5 (cart-service logic)           -- after Phase 2-4
  5.1 CartApplicationService
  5.2 CartController
  5.3 Cart gRPC server (if exists)
```

---

## Unresolved Questions

1. **InventoryServiceClient** -- currently checks stock by `productId`. Should it check by `variantId` instead? Inventory is variant-level in most systems. Need to check inventory-service API contract.
2. **Kafka events** -- cart-service may consume product events (e.g., product deleted). These handlers need updating to handle variant-level events too. Check if `deleteByProductId` in CartItemRepository is used by a Kafka consumer.
3. **Order-service impact** -- order-service calls `CartGrpcClient.getCart()` which returns `CartItem` proto. After adding variant fields to the proto, order-service will receive them but existing code won't break (new fields are ignored by old clients). However, order-service may need updating to store variant info in orders.
4. **Migration** -- since current DB uses `create-drop` (H2 in-memory), no migration script needed. For production with real DB, a migration adding `variant_id` column (NOT NULL) would need a data backfill strategy.
