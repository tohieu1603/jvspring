# Microservices Platform - Codebase Inventory Index

**Scan Date**: 2026-01-15  
**Location**: `/Users/admin/HieuTo/Base/microservices-platform/`  
**Project**: Enterprise Microservices Platform with Spring Boot 3.3.5 + Spring Cloud

---

## Quick Navigation

### 1. Comprehensive Inventory Report
**File**: `/Users/admin/HieuTo/Base/microservices-platform/reports/scout-260115-codebase-inventory.md` (927 lines, 39KB)

Complete documentation including:
- Executive summary
- All 130+ Java classes with descriptions
- Configuration file details
- Docker/infrastructure setup
- Security architecture
- API endpoint mapping
- Database schema
- Dependencies analysis
- Design patterns
- Architectural flow diagrams
- Execution commands

### 2. Quick Summary
**File**: `/Users/admin/HieuTo/Base/microservices-platform/reports/INVENTORY_SUMMARY.txt` (300+ lines, 15KB)

Condensed reference guide:
- Project structure overview
- Java source files organized by module
- Configuration files list
- Docker services
- Security highlights
- API endpoints
- Database entities
- Service layers
- Exception handling
- Dependencies
- Ports and network
- Architectural patterns

---

## Inventory Statistics

| Category | Count |
|----------|-------|
| Java Source Files | 130+ |
| Configuration Files (YAML) | 3 |
| POM Files | 5 |
| Proto Definition Files | 4 |
| Docker Compose Services | 5 |
| REST API Endpoints | 9 |
| gRPC Service Methods | 5 |
| Database Tables | 6 |
| Modules | 6 |
| Security Classes | 8+ |
| Exception Types | 5+ |

---

## Module Breakdown

### Eureka Server (Service Registry)
- **Port**: 8761
- **Files**: 2 Java + 1 config
- **Purpose**: Service discovery & registration
- **Auth**: admin:admin123

### API Gateway
- **Port**: 8080
- **Files**: 6 Java classes + 1 config
- **Purpose**: Request routing, JWT validation, load balancing
- **Key Classes**: JwtAuthenticationFilter, JwtUtil, FallbackController

### Auth Service (Primary)
- **Ports**: 8081 (REST), 9091 (gRPC)
- **Files**: 80+ Java classes + 1 proto + 1 config
- **Purpose**: User authentication, token management, authorization
- **Layers**: Interfaces → Application (CQRS) → Domain → Infrastructure
- **Database**: H2 (dev), PostgreSQL (prod)

### Common Library
- **Files**: 12 Java classes + 3 proto files
- **Purpose**: Shared exceptions, logging, monitoring, DTOs
- **Usage**: Imported by all services

---

## Key File Paths

### Java Source Files (Auth Service)

**Application Layer (CQRS)**
```
src/main/java/com/example/auth_service/application/
├── service/
│   ├── AuthenticationApplicationService.java
│   └── UserQueryApplicationService.java
├── command/
│   ├── RegisterUserCommand.java
│   ├── LoginCommand.java
│   ├── RefreshTokenCommand.java
│   ├── LogoutCommand.java
│   └── *CommandHandler.java (4 handlers)
├── query/
│   ├── GetUserByIdQuery.java
│   ├── GetUserByUsernameQuery.java
│   ├── CheckPermissionQuery.java
│   ├── CheckRoleQuery.java
│   ├── ValidateTokenQuery.java
│   └── *QueryHandler.java (5 handlers)
├── dto/
│   ├── AuthResponseDTO.java
│   └── UserDTO.java
├── common/
│   ├── Command.java
│   ├── CommandHandler.java
│   ├── Query.java
│   ├── QueryHandler.java
│   └── ValidationException.java
└── event/
    └── UserEventHandler.java
```

**Infrastructure Layer (Persistence & Security)**
```
src/main/java/com/example/auth_service/infrastructure/
├── security/
│   ├── JwtTokenProvider.java (HMAC-SHA-512)
│   ├── BCryptPasswordEncoderAdapter.java
│   └── CustomUserDetailsService.java
├── persistence/
│   ├── jpa/
│   │   ├── entity/
│   │   │   ├── UserJpaEntity.java
│   │   │   ├── RoleJpaEntity.java
│   │   │   ├── PermissionJpaEntity.java
│   │   │   └── RefreshTokenJpaEntity.java
│   │   ├── repository/
│   │   │   ├── UserJpaRepository.java
│   │   │   ├── RoleJpaRepository.java
│   │   │   └── RefreshTokenJpaRepository.java
│   │   └── mapper/
│   │       └── UserMapper.java
│   ├── UserRepositoryImpl.java
│   ├── RoleRepositoryImpl.java
│   ├── PermissionRepositoryImpl.java
│   └── RefreshTokenRepositoryImpl.java
└── event/
    └── SpringDomainEventPublisher.java
```

**Configuration**
```
src/main/java/com/example/auth_service/config/
├── SecurityConfig.java
├── DomainServiceConfig.java
├── AsyncConfig.java
├── DataInitializer.java
└── OpenApiConfig.java
```

### Configuration Files

```
/pom.xml                                             Parent POM (v1.0.0-SNAPSHOT)
/eureka-server/src/main/resources/application.yml   Eureka config (port 8761)
/api-gateway/src/main/resources/application.yml     Gateway config (port 8080)
/auth-service/src/main/resources/application.yml    Auth config (port 8081)
/docker-compose.yml                                 Infrastructure setup
/GATEWAY_GUIDE.md                                   API documentation
```

### Proto Files

```
/common-lib/src/main/proto/auth.proto               Common auth messages
/common-lib/src/main/proto/user.proto               User service contract
/common-lib/src/main/proto/product.proto            Product service contract
/auth-service/src/main/proto/auth_service.proto     Auth gRPC service definition
```

---

## Security Architecture Summary

### Authentication Flow
1. User POSTs credentials → `/api/auth/login`
2. Backend validates password (BCrypt)
3. Generate JWT token (HMAC-SHA-512)
4. Return access token (1 hr) + refresh token (7 days)
5. Client adds `Authorization: Bearer <token>` to requests

### Authorization Flow
1. Gateway intercepts protected requests
2. JwtAuthenticationFilter validates token
3. Extracts user context → adds X-User-Name, X-User-Id headers
4. Backend checks @PreAuthorize annotations
5. Role/permission validation via RBAC

### Token Security
- **Algorithm**: HMAC-SHA-512 (HS512)
- **Key Length**: 256+ bits
- **Storage**: Authorization header (Bearer scheme)
- **Validation**: Every protected request via gateway filter
- **Refresh Mechanism**: 7-day refresh tokens in database

---

## API Endpoints

### Public Endpoints (No JWT)
```
POST   /api/auth/register          Register new user
POST   /api/auth/login             Authenticate user
POST   /api/auth/refresh           Refresh access token
GET    /api/auth/validate          Validate token
```

### Protected Endpoints (JWT Required)
```
POST   /api/auth/logout            Revoke refresh token
GET    /api/auth/user/{userId}     Get user by ID
GET    /api/auth/check-permission  Check user permission
GET    /api/auth/check-role        Check user role
```

### gRPC Service (Port 9091)
```
ValidateToken(token)              Validate JWT
GetUserById(userId)                Get user details
GetUserByUsername(username)        Get user details
CheckPermission(userId, perm)      Check permission
CheckRole(userId, role)            Check role
```

---

## Database Schema

### Tables
- **users**: id, username, email, password, firstName, lastName, enabled, roles (M2M)
- **roles**: id, name, description, permissions (M2M)
- **permissions**: id, name, resource, action, description
- **user_roles**: user_id (FK), role_id (FK)
- **role_permissions**: role_id (FK), permission_id (FK)
- **refresh_tokens**: id, token, user_id (FK), expiry_date

### Unique Constraints
- users.username
- users.email

---

## Infrastructure Ports

| Service | Port | Protocol |
|---------|------|----------|
| API Gateway | 8080 | HTTP |
| Auth Service | 8081 | HTTP |
| Auth Service | 9091 | gRPC |
| Eureka Server | 8761 | HTTP |
| PostgreSQL (Auth) | 5432 | TCP |
| PostgreSQL (User) | 5433 | TCP |
| PostgreSQL (Product) | 5434 | TCP |
| Redis | 6379 | TCP |
| PgAdmin | 5050 | HTTP |

---

## Key Dependencies

| Category | Package | Version |
|----------|---------|---------|
| Spring Boot | spring-boot-starter-parent | 3.3.5 (parent), 3.5.8-SNAPSHOT (auth) |
| Spring Cloud | spring-cloud-dependencies | 2023.0.3 |
| gRPC | grpc-* | 1.70.0 (parent), 1.74.0 (auth) |
| Protobuf | protobuf-java | 4.29.2 (parent), 4.31.1 (auth) |
| JWT | jjwt-* | 0.12.6 |
| OpenAPI/Swagger | springdoc-openapi-* | 2.6.0+ |
| MapStruct | mapstruct(-processor) | 1.6.3 |
| Logging | logstash-logback-encoder | 8.0 |
| Database | h2, postgresql | Latest runtime |

---

## Architecture Patterns Used

1. **Hexagonal Architecture** - Ports & adapters pattern
2. **Layered Architecture** - Clear separation: Interfaces → Application → Domain → Infrastructure
3. **CQRS** - Separate command and query paths
4. **Repository Pattern** - Domain contracts with JPA adapters
5. **Aggregate Pattern** - User as aggregate root
6. **DTO Pattern** - Separation from entities
7. **Event-Driven** - Domain events via ApplicationEventPublisher
8. **Circuit Breaker** - Resilience4J for fault tolerance
9. **Service Discovery** - Eureka for dynamic registration
10. **Gateway Pattern** - Spring Cloud Gateway for routing
11. **Filter Pattern** - Custom gateway filters for cross-cutting concerns

---

## How to Use This Inventory

### For New Team Members
1. Start with `INVENTORY_SUMMARY.txt` for quick overview
2. Read `/GATEWAY_GUIDE.md` for API testing
3. Refer to detailed report for specific component details

### For Development Tasks
1. Find relevant class in detailed report (Section 11 - File Structure Tree)
2. Note the file path and description
3. Review related classes in the layer/module
4. Check database schema for entity fields

### For API Integration
1. Review API endpoints section in summary
2. Check GATEWAY_GUIDE.md for request/response examples
3. Note JWT header format: `Authorization: Bearer <token>`
4. Use Swagger UI at `/swagger-ui.html`

### For Security Audits
1. Review Section 6 (Security-Related Code) in detailed report
2. Check exception handling (Section 8)
3. Verify JWT token generation/validation (JwtTokenProvider.java)
4. Review role/permission checks (@PreAuthorize annotations)

### For Database Queries
1. Find entity in report Section 6 (Database Entities & Repositories)
2. Locate repository implementation (RepositoryImpl.java)
3. Check entity relationships (M2M join tables)
4. Query via repository interface

---

## Execution Quick Start

```bash
# Start all services
cd /Users/admin/HieuTo/Base/microservices-platform
./start-with-gateway.sh

# Wait ~1 minute for registration

# Access Points
Gateway: http://localhost:8080/swagger-ui.html
Eureka: http://localhost:8761 (admin:admin123)
Auth Service: http://localhost:8081/swagger-ui.html

# Stop services
./stop-with-gateway.sh
```

---

## Files at a Glance

| File | Size | Lines | Purpose |
|------|------|-------|---------|
| scout-260115-codebase-inventory.md | 39KB | 927 | Detailed comprehensive inventory |
| INVENTORY_SUMMARY.txt | 15KB | 350+ | Quick reference summary |
| pom.xml | 8KB | 253 | Parent build configuration |
| application.yml (auth-service) | 1KB | 66 | Application configuration |
| application.yml (api-gateway) | 5KB | 182 | Gateway configuration |
| application.yml (eureka-server) | 1KB | 46 | Eureka configuration |
| docker-compose.yml | 2KB | 102 | Infrastructure setup |
| GATEWAY_GUIDE.md | 8KB | 253 | API documentation & examples |

---

## Contact & Documentation

For detailed information, refer to:
- **Comprehensive Inventory**: `reports/scout-260115-codebase-inventory.md`
- **Quick Reference**: `reports/INVENTORY_SUMMARY.txt`
- **API Testing Guide**: `GATEWAY_GUIDE.md`
- **Configuration**: Each module's `application.yml`

---

**Generated**: 2026-01-15  
**Scan Tool**: Codebase Scout  
**Total Classes Documented**: 130+  
**Total Files Catalogued**: 200+

