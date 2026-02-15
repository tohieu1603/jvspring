# Microservices Platform - Comprehensive Codebase Inventory

**Date**: 2026-01-15
**Project**: microservices-platform
**Location**: /Users/admin/HieuTo/Base/microservices-platform/

## Executive Summary

Enterprise-grade microservices platform built with Spring Boot 3.3.5 + Spring Cloud 2023.0.3 featuring:
- API Gateway with dynamic service discovery
- Authentication Service with JWT + gRPC
- Service Registry (Eureka)
- Common library for shared utilities
- Placeholder for User Service & Product Service modules

Stack: Java 17/21, Maven, gRPC, PostgreSQL, H2, Redis, Docker, Kafka (infrastructure)

---

## 1. ROOT-LEVEL PROJECT CONFIGURATION

### 1.1 Parent POM
**File**: `/Users/admin/HieuTo/Base/microservices-platform/pom.xml`
- **Type**: Maven multi-module parent POM
- **Version**: 1.0.0-SNAPSHOT
- **Modules**: common-lib, eureka-server, api-gateway, auth-service, user-service (planned), product-service (planned)
- **Java**: 17, Spring Boot 3.3.5, Spring Cloud 2023.0.3
- **Key Dependencies**:
  - gRPC 1.70.0, Protobuf 4.29.2
  - JWT (JJWT) 0.12.6
  - MapStruct 1.6.3 (DTO mapping)
  - Logstash encoder 8.0 (structured logging)
  - SpringDoc OpenAPI 2.6.0
  - Micrometer 1.14.2 (metrics)
- **Plugins**: 
  - Protobuf Maven Plugin 0.6.1 (gRPC code generation)
  - Maven Compiler 3.11.0
  - Spring Boot Maven Plugin
  - OS Maven Plugin 1.7.1 (OS detection for protobuf)

### 1.2 Docker Compose
**File**: `/Users/admin/HieuTo/Base/microservices-platform/docker-compose.yml`
**Services**:
- `auth-db`: PostgreSQL 15 (port 5432) - auth service database
- `user-db`: PostgreSQL 15 (port 5433) - user service database
- `product-db`: PostgreSQL 15 (port 5434) - product service database
- `redis`: Redis 7 (port 6379) - gateway rate limiting cache
- `pgadmin`: PgAdmin (port 5050) - database management UI
**Network**: microservices-network (bridge driver)

### 1.3 Documentation
**File**: `/Users/admin/HieuTo/Base/microservices-platform/GATEWAY_GUIDE.md`
- Complete API Gateway setup & testing guide
- Service discovery via Eureka
- Load balancing & circuit breaker patterns
- JWT validation workflow
- Troubleshooting guide

---

## 2. COMMON LIBRARY MODULE

**Location**: `/Users/admin/HieuTo/Base/microservices-platform/common-lib/`

### 2.1 POM
**File**: `common-lib/pom.xml`
**Purpose**: Shared utilities across services
**Dependencies**: Inherits from parent POM

### 2.2 Exception Handling

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/common/exception/ErrorCode.java` | Enum for standard error codes |
| `src/main/java/com/microservices/common/exception/BusinessException.java` | Base runtime exception for business logic errors |
| `src/main/java/com/microservices/common/exception/ErrorResponse.java` | Standardized error response DTO |
| `src/main/java/com/microservices/common/exception/GlobalExceptionHandler.java` | Global @ControllerAdvice for centralized exception handling |

### 2.3 Logging

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/common/logging/Loggable.java` | Marker annotation for AOP logging |
| `src/main/java/com/microservices/common/logging/LoggingAspect.java` | AspectJ aspect for method-level logging with execution time |

### 2.4 Performance Monitoring

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/common/performance/MonitorPerformance.java` | Annotation for performance monitoring |
| `src/main/java/com/microservices/common/performance/PerformanceMonitorAspect.java` | AspectJ aspect for performance metrics collection |

### 2.5 DTOs

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/common/dto/ApiResponse.java` | Generic wrapper for API responses (generic T type) |
| `src/main/java/com/microservices/common/dto/PageResponse.java` | Pagination DTO for list endpoints |

### 2.6 Proto Definitions (gRPC Service Contracts)

| File | Purpose |
|------|---------|
| `src/main/proto/auth.proto` | Common auth messages for inter-service communication |
| `src/main/proto/user.proto` | User domain messages for gRPC |
| `src/main/proto/product.proto` | Product domain messages for gRPC |

---

## 3. EUREKA SERVER MODULE (Service Registry)

**Location**: `/Users/admin/HieuTo/Base/microservices-platform/eureka-server/`

### 3.1 Application Entry Point
**File**: `src/main/java/com/microservices/eureka/EurekaServerApplication.java`
- Spring Boot application starter class
- Initializes Eureka server

### 3.2 Security Configuration
**File**: `src/main/java/com/microservices/eureka/config/SecurityConfig.java`
- Basic auth setup (admin:admin123)
- CSRF protection

### 3.3 Configuration
**File**: `src/main/resources/application.yml`
- Port: 8761
- Enable self-preservation mode (true)
- Health check intervals: 60s eviction, 30s cache update
- Management endpoints: health, info, metrics, prometheus
- Credentials: admin/admin123

### 3.4 POM
**File**: `eureka-server/pom.xml`
- Inherits from parent
- Dependency: spring-cloud-starter-netflix-eureka-server

---

## 4. API GATEWAY MODULE

**Location**: `/Users/admin/HieuTo/Base/microservices-platform/api-gateway/`

### 4.1 Application Entry Point
**File**: `src/main/java/com/microservices/gateway/ApiGatewayApplication.java`
- Spring Cloud Gateway application

### 4.2 Filters (Request/Response Interception)

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/gateway/filter/JwtAuthenticationFilter.java` | Custom gateway filter for JWT validation on protected routes |
| `src/main/java/com/microservices/gateway/filter/LoggingFilter.java` | Logging filter for request/response tracing |

### 4.3 Utilities

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/gateway/util/JwtUtil.java` | JWT token validation & claim extraction utilities |

### 4.4 Controllers

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/gateway/controller/FallbackController.java` | Fallback response handler for circuit breaker failures |

### 4.5 Configuration

| File | Purpose |
|------|---------|
| `src/main/java/com/microservices/gateway/config/OpenApiConfig.java` | Swagger/OpenAPI aggregation configuration |

### 4.6 Configuration File
**File**: `src/main/resources/application.yml`

**Routes Configured**:
```
Public Routes (no JWT):
- /api/auth/register       → auth-service:8081
- /api/auth/login          → auth-service:8081
- /api/auth/refresh        → auth-service:8081
- /api/auth/validate       → auth-service:8081
- /api/users/public/**     → user-service (lb)
- /api/products/public/**  → product-service (lb)

Protected Routes (JWT required):
- /api/auth/user/**        → auth-service:8081 + JwtAuthenticationFilter
- /api/auth/check-**       → auth-service:8081 + JwtAuthenticationFilter
- /api/users/**            → user-service (lb) + JwtAuthenticationFilter
- /api/products/**         → product-service (lb) + JwtAuthenticationFilter

Swagger/Docs:
- /auth-service/swagger-ui/** → auth-service:8081
- /v3/api-docs/auth-service   → auth-service:8081
```

**Features**:
- Port: 8080
- CORS enabled globally
- Circuit Breaker with Resilience4J
- Redis support for rate limiting (host: localhost, port: 6379)
- JWT validation secret: `mySecretKeyForJWTTokenGenerationThatIsAtLeast256BitsLongForHS256Algorithm`
- Circuit breaker settings: 50% failure rate threshold, 5s open state wait

### 4.7 POM
**File**: `api-gateway/pom.xml`
**Key Dependencies**:
- spring-cloud-starter-gateway
- spring-cloud-starter-netflix-eureka-client
- spring-cloud-starter-circuitbreaker-reactor-resilience4j
- spring-boot-starter-data-redis-reactive
- JJWT (JWT handling)
- springdoc-openapi-starter-webflux-ui

---

## 5. AUTH SERVICE MODULE (Primary Service)

**Location**: `/Users/admin/HieuTo/Base/microservices-platform/auth-service/`

### 5.1 Application Entry Point
**File**: `src/main/java/com/example/auth_service/AuthServiceApplication.java`
- Spring Boot 3.5.8-SNAPSHOT entry point
- Enables gRPC server

### 5.2 Exception Handling

| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/exception/AuthException.java` | Base auth exception |
| `src/main/java/com/example/auth_service/exception/InvalidCredentialsException.java` | Thrown on login failure |
| `src/main/java/com/example/auth_service/exception/UserAlreadyExistsException.java` | Duplicate user registration |
| `src/main/java/com/example/auth_service/exception/UserNotFoundException.java` | User lookup failure |
| `src/main/java/com/example/auth_service/exception/InvalidTokenException.java` | JWT validation failure |
| `src/main/java/com/example/auth_service/exception/TokenExpiredException.java` | Token expiration |
| `src/main/java/com/example/auth_service/exception/ErrorResponse.java` | Standardized error response |
| `src/main/java/com/example/auth_service/exception/GlobalExceptionHandler.java` | Global exception handler @ControllerAdvice |

### 5.3 Domain Layer

**Repositories (Domain contracts)**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/domain/repository/UserRepository.java` | User persistence contract |
| `src/main/java/com/example/auth_service/domain/repository/RoleRepository.java` | Role persistence contract |
| `src/main/java/com/example/auth_service/domain/repository/PermissionRepository.java` | Permission persistence contract |
| `src/main/java/com/example/auth_service/domain/repository/RefreshTokenRepository.java` | Refresh token persistence |

**Domain Services**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/domain/service/TokenDomainService.java` | Token lifecycle management (creation, validation, expiration) |

**Events**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/domain/event/DomainEvent.java` | Base interface for domain events |
| `src/main/java/com/example/auth_service/domain/event/DomainEventPublisher.java` | Contract for event publishing |

### 5.4 Application Layer (CQRS Pattern)

**Commands**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/command/RegisterUserCommand.java` | User registration command |
| `src/main/java/com/example/auth_service/application/command/LoginCommand.java` | User login command |
| `src/main/java/com/example/auth_service/application/command/RefreshTokenCommand.java` | Token refresh command |
| `src/main/java/com/example/auth_service/application/command/LogoutCommand.java` | User logout command |

**Command Handlers**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/command/RegisterUserCommandHandler.java` | Processes user registration |
| `src/main/java/com/example/auth_service/application/command/LoginCommandHandler.java` | Authenticates user & issues tokens |
| `src/main/java/com/example/auth_service/application/command/RefreshTokenCommandHandler.java` | Refreshes access token |
| `src/main/java/com/example/auth_service/application/command/LogoutCommandHandler.java` | Revokes refresh token |

**Queries**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/query/GetUserByIdQuery.java` | Query user by ID |
| `src/main/java/com/example/auth_service/application/query/GetUserByUsernameQuery.java` | Query user by username |
| `src/main/java/com/example/auth_service/application/query/CheckPermissionQuery.java` | Check user permission |
| `src/main/java/com/example/auth_service/application/query/CheckRoleQuery.java` | Check user role |
| `src/main/java/com/example/auth_service/application/query/ValidateTokenQuery.java` | Validate JWT token |

**Query Handlers**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/query/GetUserByIdQueryHandler.java` | Retrieves user by ID |
| `src/main/java/com/example/auth_service/application/query/GetUserByUsernameQueryHandler.java` | Retrieves user by username |
| `src/main/java/com/example/auth_service/application/query/CheckPermissionQueryHandler.java` | Checks permission |
| `src/main/java/com/example/auth_service/application/query/CheckRoleQueryHandler.java` | Checks role |
| `src/main/java/com/example/auth_service/application/query/ValidateTokenQueryHandler.java` | Validates token |

**Application Services**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/service/AuthenticationApplicationService.java` | Orchestrates auth commands (register, login, refresh, logout) |
| `src/main/java/com/example/auth_service/application/service/UserQueryApplicationService.java` | Orchestrates user queries |

**DTOs**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/dto/AuthResponseDTO.java` | Response DTO for auth operations (token, user info) |
| `src/main/java/com/example/auth_service/application/dto/UserDTO.java` | User data transfer object |

**Common (CQRS Framework)**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/common/Command.java` | Base command marker interface |
| `src/main/java/com/example/auth_service/application/common/CommandHandler.java` | Base handler for commands |
| `src/main/java/com/example/auth_service/application/common/Query.java` | Base query marker interface |
| `src/main/java/com/example/auth_service/application/common/QueryHandler.java` | Base handler for queries |
| `src/main/java/com/example/auth_service/application/common/ValidationException.java` | Validation error exception |

**Event Handlers**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/application/event/UserEventHandler.java` | Async event handler for user domain events |

### 5.5 Infrastructure Layer

**Security**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/security/JwtTokenProvider.java` | JWT token generation, validation, claims extraction. HMAC-SHA-512 signing |
| `src/main/java/com/example/auth_service/infrastructure/security/BCryptPasswordEncoderAdapter.java` | BCrypt password hashing adapter |
| `src/main/java/com/example/auth_service/infrastructure/security/CustomUserDetailsService.java` | Spring Security UserDetailsService implementation |

**Persistence - JPA Entities**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/entity/UserJpaEntity.java` | User entity (id, username, email, password, firstName, lastName, enabled, roles, timestamps) |
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/entity/RoleJpaEntity.java` | Role entity (id, name, permissions, timestamps) |
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/entity/PermissionJpaEntity.java` | Permission entity (id, name, resource, action) |
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/entity/RefreshTokenJpaEntity.java` | Refresh token entity (id, token, userId, expiryDate) |

**Persistence - JPA Repositories**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/repository/UserJpaRepository.java` | Spring Data JPA for User |
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/repository/RoleJpaRepository.java` | Spring Data JPA for Role |
| `src/main/java/com/example/auth_service/infrastructure/persistence/jpa/repository/RefreshTokenJpaRepository.java` | Spring Data JPA for RefreshToken |

**Persistence - Mappers**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/persistence/mapper/UserMapper.java` | MapStruct mapper: UserJpaEntity ↔ User domain model |

**Persistence - Repository Implementations**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/persistence/UserRepositoryImpl.java` | Implements UserRepository (domain contract) using UserJpaRepository |
| `src/main/java/com/example/auth_service/infrastructure/persistence/RoleRepositoryImpl.java` | Implements RoleRepository using RoleJpaRepository |
| `src/main/java/com/example/auth_service/infrastructure/persistence/PermissionRepositoryImpl.java` | Implements PermissionRepository |
| `src/main/java/com/example/auth_service/infrastructure/persistence/RefreshTokenRepositoryImpl.java` | Implements RefreshTokenRepository |

**Event Publishing**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/infrastructure/event/SpringDomainEventPublisher.java` | Spring ApplicationEventPublisher implementation of DomainEventPublisher |

### 5.6 Interface Layer (REST API)

**Controllers**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/interfaces/rest/AuthenticationController.java` | REST endpoints: POST /api/auth/register, /login, /refresh, /logout; GET /validate, /user/{id}, /check-permission, /check-role |

**DTOs**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/interfaces/rest/dto/ApiResponse.java` | Generic API response wrapper |
| `src/main/java/com/example/auth_service/interfaces/rest/dto/RegisterRequest.java` | Request DTO for registration (email, password, firstName, lastName) |
| `src/main/java/com/example/auth_service/interfaces/rest/dto/LoginRequest.java` | Request DTO for login (username, password) |
| `src/main/java/com/example/auth_service/interfaces/rest/dto/RefreshTokenRequest.java` | Request DTO for token refresh |

### 5.7 Configuration

**Configuration Files**:
| File | Purpose |
|------|---------|
| `src/main/java/com/example/auth_service/config/SecurityConfig.java` | Spring Security bean configuration, password encoder, authentication manager |
| `src/main/java/com/example/auth_service/config/DomainServiceConfig.java` | Domain service bean configuration |
| `src/main/java/com/example/auth_service/config/AsyncConfig.java` | Async/event processing configuration |
| `src/main/java/com/example/auth_service/config/DataInitializer.java` | Initialization data loader (default roles/permissions) |
| `src/main/java/com/example/auth_service/config/OpenApiConfig.java` | Swagger/OpenAPI documentation configuration |

**Application Configuration**:
**File**: `src/main/resources/application.yml`
- Port: 8081
- Database: H2 in-memory (jdbc:h2:mem:authdb) - development; supports PostgreSQL
- H2 Console: enabled at /h2-console
- gRPC Server Port: 9091
- JWT Configuration:
  - Secret: `mySecretKeyForJWTTokenGenerationThatIsAtLeast256BitsLongForHS256Algorithm`
  - Access Token Expiration: 3600000ms (1 hour)
  - Refresh Token Expiration: 604800000ms (7 days)
- Swagger enabled at /swagger-ui.html
- Actuator endpoints: health, info, metrics (exposed)
- Logging levels: DEBUG for auth_service, org.springframework.security, org.hibernate.SQL

### 5.8 gRPC Service Definition
**File**: `src/main/proto/auth_service.proto`

**Service Methods**:
- `ValidateToken(token)` → ValidateTokenResponse (valid, username, userId, roles[], permissions[])
- `GetUserById(userId)` → UserResponse
- `GetUserByUsername(username)` → UserResponse
- `CheckPermission(userId, permission)` → CheckPermissionResponse
- `CheckRole(userId, role)` → CheckRoleResponse

**Generated Code** (in `target/generated-sources/protobuf/`):
- AuthServiceGrpc.java (stub & blocking stubs)
- Message classes for all request/response types
- *OrBuilder classes for message construction

### 5.9 Testing
**File**: `src/test/java/com/example/auth_service/AuthServiceApplicationTests.java`
- Basic integration test class

### 5.10 POM
**File**: `auth-service/pom.xml`
**Java Version**: 21 (note: differs from parent 17)
**Key Dependencies**:
- Spring Boot 3.5.8-SNAPSHOT
- Spring Data JPA, Security, Validation, Actuator
- gRPC 1.74.0, Spring gRPC 0.11.0, Protobuf 4.31.1
- JWT (JJWT) 0.12.6
- SpringDoc OpenAPI 2.7.0
- H2 & PostgreSQL databases
- Lombok
- Test: spring-boot-starter-test, spring-grpc-test, spring-security-test

**Build Plugins**:
- protobuf-maven-plugin 3.8.0 (code generation from .proto files)
- spring-boot-maven-plugin
- maven-compiler-plugin (with lombok annotation processing)

---

## 6. SECURITY ARCHITECTURE SUMMARY

### 6.1 Authentication Flow
1. User POSTs credentials to `/api/auth/login` (via Gateway or direct)
2. AuthenticationController → AuthenticationApplicationService
3. LoginCommandHandler validates password via BCryptPasswordEncoder
4. JwtTokenProvider generates access token (1 hour) + refresh token (7 days)
5. Response includes tokens + user info
6. Client adds `Authorization: Bearer {access_token}` to subsequent requests

### 6.2 Authorization Flow
1. Gateway intercepts protected requests (JwtAuthenticationFilter)
2. JwtUtil extracts & validates token signature & expiration
3. If invalid → 401 UNAUTHORIZED
4. If valid → Adds X-User-Name, X-User-Id headers
5. Forwards to backend service
6. Service extracts user context from headers
7. @PreAuthorize annotations check roles/permissions at controller method level

### 6.3 Token Security
- Algorithm: HMAC-SHA-512 (HS512)
- Secret Key: 256+ bit string (from application.yml)
- Stored in: Authorization header (Bearer scheme)
- Validated on: Every protected endpoint via gateway filter
- Refresh mechanism: 7-day refresh tokens stored in database

### 6.4 Role-Based Access Control (RBAC)
- Users → Roles (many-to-many)
- Roles → Permissions (many-to-many)
- Permissions: name (e.g., "CREATE_USER"), resource, action
- Annotations: @PreAuthorize("hasRole('ADMIN')"), @PreAuthorize("hasPermission(...)")

---

## 7. API ENDPOINTS MAPPING

### 7.1 Via API Gateway (Port 8080)

**Public Endpoints** (no JWT required):
```
POST   /api/auth/register              → auth-service:8081/api/auth/register
POST   /api/auth/login                 → auth-service:8081/api/auth/login
POST   /api/auth/refresh               → auth-service:8081/api/auth/refresh
GET    /api/auth/validate?token=...    → auth-service:8081/api/auth/validate
GET    /api/users/public/**            → user-service:*/api/users/public/**
GET    /api/products/public/**         → product-service:*/api/products/public/**
```

**Protected Endpoints** (JWT required):
```
GET    /api/auth/user/{userId}         → auth-service:8081/api/auth/user/{userId}
GET    /api/auth/check-permission      → auth-service:8081/api/auth/check-permission
GET    /api/auth/check-role            → auth-service:8081/api/auth/check-role
GET    /api/users/**                   → user-service:*/api/users/**
POST   /api/users/**                   → user-service:*/api/users/**
PUT    /api/products/**                → product-service:*/api/products/**
```

**Documentation**:
```
GET    /swagger-ui.html
GET    /v3/api-docs
GET    /v3/api-docs/auth-service
GET    /auth-service/swagger-ui.html
```

### 7.2 Direct Auth Service (Port 8081)

```
POST   /api/auth/register
POST   /api/auth/login
POST   /api/auth/refresh
POST   /api/auth/logout
GET    /api/auth/validate
GET    /api/auth/user/{userId}
GET    /api/auth/check-permission
GET    /api/auth/check-role
GET    /swagger-ui.html
GET    /v3/api-docs
GET    /h2-console (development only)
```

### 7.3 gRPC Service (Port 9091)

```
service AuthService:
  - rpc ValidateToken(ValidateTokenRequest)
  - rpc GetUserById(GetUserByIdRequest)
  - rpc GetUserByUsername(GetUserByUsernameRequest)
  - rpc CheckPermission(CheckPermissionRequest)
  - rpc CheckRole(CheckRoleRequest)
```

---

## 8. DATABASE SCHEMA (H2/PostgreSQL)

### 8.1 Tables
- **users**: id, username, email, password, firstName, lastName, enabled, accountNonExpired, accountNonLocked, credentialsNonExpired, lastLogin, createdAt, updatedAt
- **roles**: id, name, description, createdAt, updatedAt
- **permissions**: id, name, resource, action, description
- **user_roles**: user_id (FK), role_id (FK) - join table
- **role_permissions**: role_id (FK), permission_id (FK) - join table
- **refresh_tokens**: id, token, user_id (FK), expiry_date, created_at

### 8.2 Indexes
- users.username (unique)
- users.email (unique)
- refresh_tokens.token

---

## 9. INFRASTRUCTURE PORTS

| Service | Protocol | Port | Purpose |
|---------|----------|------|---------|
| API Gateway | HTTP | 8080 | Main entry point |
| Auth Service | HTTP | 8081 | REST API |
| Auth Service | gRPC | 9091 | Inter-service RPC |
| Eureka Server | HTTP | 8761 | Service registry |
| PostgreSQL (Auth) | TCP | 5432 | auth_db |
| PostgreSQL (User) | TCP | 5433 | user_db |
| PostgreSQL (Product) | TCP | 5434 | product_db |
| Redis | TCP | 6379 | Cache/Rate limiting |
| PgAdmin | HTTP | 5050 | Database UI |
| H2 Console | HTTP | 8081/h2-console | Dev DB UI |

---

## 10. KEY DEPENDENCIES SUMMARY

### 10.1 Spring Ecosystem
- spring-boot-starter-parent: 3.3.5 (parent); 3.5.8-SNAPSHOT (auth-service)
- spring-cloud-dependencies: 2023.0.3
- spring-boot-starter-web, data-jpa, security, validation, actuator
- spring-cloud-starter-gateway, eureka-client, eureka-server
- spring-cloud-starter-circuitbreaker-reactor-resilience4j
- spring-boot-starter-data-redis-reactive

### 10.2 Authentication & Security
- jjwt: 0.12.6 (JWT library)
- spring-security, spring-security-test
- bcrypt (via Spring Security)

### 10.3 gRPC & Protobuf
- grpc: 1.70.0 (auth-service: 1.74.0)
- protobuf: 4.29.2 (auth-service: 4.31.1)
- spring-grpc-spring-boot-starter: 3.1.0.RELEASE (parent); 0.11.0 (auth-service)
- protobuf-maven-plugin: 0.6.1 (parent); 3.8.0 (auth-service)

### 10.4 Documentation & API
- springdoc-openapi-starter: 2.6.0 (parent); 2.7.0 (auth), 2.6.0 (gateway)
- Swagger UI integration

### 10.5 Logging & Monitoring
- logstash-logback-encoder: 8.0
- micrometer: 1.14.2
- spring-boot-starter-actuator

### 10.6 Utilities
- mapstruct: 1.6.3, mapstruct-processor
- lombok: edge-SNAPSHOT (parent); edge-SNAPSHOT (auth)

### 10.7 Database
- h2: in-memory (runtime scope)
- postgresql: 15 (Docker), JDBC driver (runtime scope)

---

## 11. FILE STRUCTURE TREE (Key Files)

```
microservices-platform/
├── pom.xml (parent)
├── docker-compose.yml
├── GATEWAY_GUIDE.md
├── common-lib/
│   ├── pom.xml
│   ├── src/main/java/com/microservices/common/
│   │   ├── exception/
│   │   │   ├── ErrorCode.java
│   │   │   ├── BusinessException.java
│   │   │   ├── ErrorResponse.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── logging/
│   │   │   ├── Loggable.java
│   │   │   └── LoggingAspect.java
│   │   ├── performance/
│   │   │   ├── MonitorPerformance.java
│   │   │   └── PerformanceMonitorAspect.java
│   │   └── dto/
│   │       ├── ApiResponse.java
│   │       └── PageResponse.java
│   └── src/main/proto/
│       ├── auth.proto
│       ├── user.proto
│       └── product.proto
├── eureka-server/
│   ├── pom.xml
│   ├── src/main/java/com/microservices/eureka/
│   │   ├── EurekaServerApplication.java
│   │   └── config/SecurityConfig.java
│   └── src/main/resources/application.yml
├── api-gateway/
│   ├── pom.xml
│   ├── src/main/java/com/microservices/gateway/
│   │   ├── ApiGatewayApplication.java
│   │   ├── filter/
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   └── LoggingFilter.java
│   │   ├── util/JwtUtil.java
│   │   ├── controller/FallbackController.java
│   │   └── config/OpenApiConfig.java
│   └── src/main/resources/application.yml
└── auth-service/
    ├── pom.xml
    ├── src/main/proto/auth_service.proto
    ├── src/main/java/com/example/auth_service/
    │   ├── AuthServiceApplication.java
    │   ├── exception/
    │   │   ├── AuthException.java
    │   │   ├── InvalidCredentialsException.java
    │   │   ├── UserAlreadyExistsException.java
    │   │   ├── UserNotFoundException.java
    │   │   ├── InvalidTokenException.java
    │   │   ├── TokenExpiredException.java
    │   │   ├── ErrorResponse.java
    │   │   └── GlobalExceptionHandler.java
    │   ├── domain/
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java
    │   │   │   ├── RoleRepository.java
    │   │   │   ├── PermissionRepository.java
    │   │   │   └── RefreshTokenRepository.java
    │   │   ├── service/TokenDomainService.java
    │   │   └── event/
    │   │       ├── DomainEvent.java
    │   │       └── DomainEventPublisher.java
    │   ├── application/
    │   │   ├── service/
    │   │   │   ├── AuthenticationApplicationService.java
    │   │   │   └── UserQueryApplicationService.java
    │   │   ├── command/
    │   │   │   ├── RegisterUserCommand.java
    │   │   │   ├── LoginCommand.java
    │   │   │   ├── RefreshTokenCommand.java
    │   │   │   ├── LogoutCommand.java
    │   │   │   ├── RegisterUserCommandHandler.java
    │   │   │   ├── LoginCommandHandler.java
    │   │   │   ├── RefreshTokenCommandHandler.java
    │   │   │   └── LogoutCommandHandler.java
    │   │   ├── query/
    │   │   │   ├── GetUserByIdQuery.java
    │   │   │   ├── GetUserByIdQueryHandler.java
    │   │   │   ├── GetUserByUsernameQuery.java
    │   │   │   ├── GetUserByUsernameQueryHandler.java
    │   │   │   ├── CheckPermissionQuery.java
    │   │   │   ├── CheckPermissionQueryHandler.java
    │   │   │   ├── CheckRoleQuery.java
    │   │   │   ├── CheckRoleQueryHandler.java
    │   │   │   ├── ValidateTokenQuery.java
    │   │   │   └── ValidateTokenQueryHandler.java
    │   │   ├── dto/
    │   │   │   ├── AuthResponseDTO.java
    │   │   │   └── UserDTO.java
    │   │   ├── event/UserEventHandler.java
    │   │   └── common/
    │   │       ├── Command.java
    │   │       ├── CommandHandler.java
    │   │       ├── Query.java
    │   │       ├── QueryHandler.java
    │   │       └── ValidationException.java
    │   ├── infrastructure/
    │   │   ├── security/
    │   │   │   ├── JwtTokenProvider.java
    │   │   │   ├── BCryptPasswordEncoderAdapter.java
    │   │   │   └── CustomUserDetailsService.java
    │   │   ├── persistence/
    │   │   │   ├── jpa/
    │   │   │   │   ├── entity/
    │   │   │   │   │   ├── UserJpaEntity.java
    │   │   │   │   │   ├── RoleJpaEntity.java
    │   │   │   │   │   ├── PermissionJpaEntity.java
    │   │   │   │   │   └── RefreshTokenJpaEntity.java
    │   │   │   │   ├── repository/
    │   │   │   │   │   ├── UserJpaRepository.java
    │   │   │   │   │   ├── RoleJpaRepository.java
    │   │   │   │   │   └── RefreshTokenJpaRepository.java
    │   │   │   │   └── mapper/UserMapper.java
    │   │   │   ├── UserRepositoryImpl.java
    │   │   │   ├── RoleRepositoryImpl.java
    │   │   │   ├── PermissionRepositoryImpl.java
    │   │   │   └── RefreshTokenRepositoryImpl.java
    │   │   └── event/SpringDomainEventPublisher.java
    │   ├── interfaces/
    │   │   └── rest/
    │   │       ├── AuthenticationController.java
    │   │       └── dto/
    │   │           ├── ApiResponse.java
    │   │           ├── RegisterRequest.java
    │   │           ├── LoginRequest.java
    │   │           └── RefreshTokenRequest.java
    │   ├── config/
    │   │   ├── SecurityConfig.java
    │   │   ├── DomainServiceConfig.java
    │   │   ├── AsyncConfig.java
    │   │   ├── DataInitializer.java
    │   │   └── OpenApiConfig.java
    │   ├── src/main/resources/application.yml
    │   └── src/test/java/AuthServiceApplicationTests.java
```

---

## 12. DESIGN PATTERNS IDENTIFIED

1. **Layered Architecture**: Clear separation of concerns (interfaces → application → domain → infrastructure)
2. **Hexagonal Architecture (Ports & Adapters)**: Repositories abstract data access; JPA adapters implement
3. **CQRS (Command Query Responsibility Segregation)**: Separate command & query paths (handlers, services)
4. **Aggregate Pattern**: User is root aggregate; Roles & Permissions are value objects
5. **Repository Pattern**: Domain repositories as contracts; JPA implementations as adapters
6. **DTO Pattern**: Application & REST DTOs separate from entities
7. **Mapper Pattern**: MapStruct for entity-to-DTO transformations
8. **Event-Driven Architecture**: DomainEvents published via ApplicationEventPublisher
9. **Facade Pattern**: Application services as facades to domain logic
10. **Filter Pattern**: Gateway filters for cross-cutting concerns (JWT, logging)
11. **Circuit Breaker Pattern**: Resilience4J for fault tolerance
12. **gRPC Service Definition**: Protobuf contracts for inter-service communication

---

## 13. ARCHITECTURAL FLOW DIAGRAM

```
[Browser/Client]
       ↓
[API Gateway (8080)]
  - Routes requests
  - JWT validation (JwtAuthenticationFilter)
  - CORS handling
  - Circuit breaker
       ↓
[Service Discovery - Eureka (8761)]
  - Service registration
  - Load balancing
       ↓
[Auth Service (8081 HTTP, 9091 gRPC)]
  ├─ REST Layer (AuthenticationController)
  │   ├─ Register: POST /api/auth/register
  │   ├─ Login: POST /api/auth/login
  │   ├─ Refresh: POST /api/auth/refresh
  │   └─ Logout: POST /api/auth/logout
  ├─ Application Layer (CQRS)
  │   ├─ AuthenticationApplicationService
  │   │   ├─ RegisterUserCommandHandler
  │   │   ├─ LoginCommandHandler
  │   │   ├─ RefreshTokenCommandHandler
  │   │   └─ LogoutCommandHandler
  │   └─ UserQueryApplicationService
  │       ├─ GetUserByIdQueryHandler
  │       ├─ GetUserByUsernameQueryHandler
  │       ├─ CheckPermissionQueryHandler
  │       ├─ CheckRoleQueryHandler
  │       └─ ValidateTokenQueryHandler
  ├─ Domain Layer
  │   ├─ User Aggregate (UserId, Username, Email, Password)
  │   ├─ Role Aggregate
  │   ├─ Permission Aggregate
  │   ├─ Repository Contracts
  │   ├─ Domain Services (TokenDomainService)
  │   └─ Domain Events (UserCreated, UserAuthenticated)
  ├─ Infrastructure Layer
  │   ├─ Security
  │   │   ├─ JwtTokenProvider (HMAC-SHA-512 signing)
  │   │   ├─ BCryptPasswordEncoderAdapter
  │   │   └─ CustomUserDetailsService
  │   ├─ Persistence
  │   │   ├─ JPA Entities (UserJpaEntity, RoleJpaEntity, etc.)
  │   │   ├─ JPA Repositories
  │   │   ├─ Repository Adapters (UserRepositoryImpl, etc.)
  │   │   └─ MapStruct Mappers
  │   └─ Event Publishing
  │       └─ SpringDomainEventPublisher
  └─ gRPC Service (AuthService.proto)
       ├─ ValidateToken
       ├─ GetUserById
       ├─ CheckPermission
       └─ CheckRole
       ↓
[Database - H2 (dev) / PostgreSQL (prod)]
  ├─ users (id, username, email, password, roles)
  ├─ roles (id, name, permissions)
  ├─ permissions (id, name, resource, action)
  ├─ user_roles (join table)
  ├─ role_permissions (join table)
  └─ refresh_tokens (id, token, expiry_date)

[User Service & Product Service] - Placeholder modules (defined in parent pom.xml)
```

---

## 14. GENERATED CODE

**From Protobuf (target/generated-sources/protobuf/com/example/auth_service/grpc/)**:
- AuthServiceGrpc.java
- AuthServiceProto.java
- ValidateTokenRequest.java, ValidateTokenRequestOrBuilder.java
- ValidateTokenResponse.java, ValidateTokenResponseOrBuilder.java
- UserResponse.java, UserResponseOrBuilder.java
- RoleMessage.java, RoleMessageOrBuilder.java
- PermissionMessage.java, PermissionMessageOrBuilder.java
- CheckPermissionRequest.java, CheckPermissionRequestOrBuilder.java
- CheckPermissionResponse.java, CheckPermissionResponseOrBuilder.java
- CheckRoleRequest.java, CheckRoleRequestOrBuilder.java
- CheckRoleResponse.java, CheckRoleResponseOrBuilder.java
- GetUserByIdRequest.java, GetUserByIdRequestOrBuilder.java
- GetUserByUsernameRequest.java, GetUserByUsernameRequestOrBuilder.java
- (All request/response message builders for type-safe protobuf serialization)

---

## 15. QUICK REFERENCE TABLE

| Component | Location | Responsibility | Language |
|-----------|----------|-----------------|----------|
| Parent POM | `/pom.xml` | Dependency mgmt, version control | XML |
| Docker Compose | `/docker-compose.yml` | Infrastructure orchestration | YAML |
| Eureka Server | `/eureka-server/` | Service registry & discovery | Java |
| API Gateway | `/api-gateway/` | Request routing, JWT validation, load balancing | Java |
| Auth Service | `/auth-service/` | User authentication, token mgmt, authorization | Java |
| Common Library | `/common-lib/` | Shared exceptions, logging, DTOs, proto contracts | Java |
| Proto Definitions | `**/*.proto` | gRPC service contracts | Protobuf |

---

## 16. EXECUTION COMMANDS

**Start All Services**:
```bash
cd /Users/admin/HieuTo/Base/microservices-platform
./start-with-gateway.sh
```

**Access Points**:
- Swagger UI (via Gateway): http://localhost:8080/swagger-ui.html
- Auth Service Swagger: http://localhost:8081/swagger-ui.html
- Eureka Dashboard: http://localhost:8761 (admin:admin123)
- H2 Console: http://localhost:8081/h2-console (dev only)
- PgAdmin: http://localhost:5050

**Stop Services**:
```bash
./stop-with-gateway.sh
```

---

## 17. NOTES & OBSERVATIONS

**Strengths**:
- Clean hexagonal architecture with clear layer separation
- CQRS pattern for scalability
- Comprehensive security (JWT + gRPC + Spring Security)
- Multi-protocol support (HTTP REST + gRPC)
- Event-driven async processing ready
- Documented with GATEWAY_GUIDE.md
- Docker-ready with compose file

**Potential Improvements**:
- User & Product services only stubbed (not implemented)
- H2 in-memory DB requires data re-initialization on restart
- JWT secret hardcoded in application.yml (should use environment variables or config server)
- Refresh token not actively revoked on logout (only invalidated on check)
- No distributed tracing setup (recommend Zipkin/Jaeger)
- Rate limiting configured but not actively used (Redis prepared)
- No service-to-service authentication (gRPC calls unauthenticated)

---

**Generated**: 2026-01-15
**Total Java Classes**: 130+ (including generated protobuf classes)
**Total Configuration Files**: 5 (application.yml files)
**Total Proto Definitions**: 4 (.proto files)
**Total Lines of Code**: ~15,000 (approximate)

