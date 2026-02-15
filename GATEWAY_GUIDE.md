# API Gateway Guide - Microservices Platform

## Chạy Tất Cả Services Qua API Gateway

### Quick Start

```bash
cd /Users/admin/HieuTo/Base/microservices-platform

# Start all services (Eureka, Auth Service, API Gateway)
./start-with-gateway.sh

# Đợi ~1 phút để tất cả services khởi động và register
```

## Architecture Flow

```
Browser/Client
    ↓
API Gateway (8080)
    ↓ (Service Discovery)
Eureka Server (8761)
    ↓ (Load Balancing)
Auth Service (8081)
    ↓
PostgreSQL, Redis, Kafka
```

## Access Points

### Via API Gateway (RECOMMENDED)

**Swagger UI**: http://localhost:8080/api/v1/swagger-ui.html

**API Endpoints:**
```bash
# Public endpoints (no authentication)
POST http://localhost:8080/api/v1/auth/register
POST http://localhost:8080/api/v1/auth/login
POST http://localhost:8080/api/v1/auth/refresh

# Protected endpoints (require JWT Bearer token)
GET  http://localhost:8080/api/v1/users/{userId}
GET  http://localhost:8080/api/v1/users/{userId}/permissions
POST http://localhost:8080/api/v1/users/{userId}/roles
```

### Direct Access (for debugging)

- **Auth Service**: http://localhost:8081/swagger-ui.html
- **Eureka Dashboard**: http://localhost:8761 (username: admin, password: admin123)
- **API Gateway Health**: http://localhost:8080/actuator/health

## API Gateway Features

### 1. Service Discovery
Gateway tự động tìm Auth Service qua Eureka, không cần hardcode địa chỉ.

### 2. Load Balancing
Nếu có nhiều instance của Auth Service, Gateway sẽ tự động load balance.

### 3. Circuit Breaker
Nếu Auth Service down, Gateway sẽ trả về fallback response thay vì error.

### 4. JWT Validation
Gateway check JWT cho protected endpoints trước khi forward request.

### 5. CORS Handling
Gateway xử lý CORS cho tất cả services.

## Test Flow via API Gateway

### 1. Register User (via Gateway)

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123",
    "firstName": "Test",
    "lastName": "User"
  }'
```

Response:
```json
{
  "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
  "refreshToken": "uuid-here",
  "tokenType": "Bearer",
  "user": {
    "userId": "...",
    "email": "user@example.com",
    "firstName": "Test",
    "lastName": "User",
    "status": "ACTIVE",
    "roles": ["USER"]
  }
}
```

### 2. Login (via Gateway)

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123"
  }'
```

### 3. Access Protected Endpoint (via Gateway)

```bash
curl -X GET http://localhost:8080/api/v1/users/{userId} \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```

## Using Swagger UI via Gateway

1. Open: http://localhost:8080/api/v1/swagger-ui.html
2. Try **POST** `/api/v1/auth/register` or `/api/v1/auth/login`
3. Copy the `accessToken` from response
4. Click **Authorize** button at top
5. Enter: `Bearer YOUR_ACCESS_TOKEN`
6. Now you can test protected endpoints

## Gateway Routes Configuration

Auth Service routes trong API Gateway:

```yaml
# Public routes (no JWT)
/api/v1/auth/register  → auth-service:8081/api/v1/auth/register
/api/v1/auth/login     → auth-service:8081/api/v1/auth/login
/api/v1/auth/refresh   → auth-service:8081/api/v1/auth/refresh

# Protected routes (requires JWT)
/api/v1/users/**       → auth-service:8081/api/v1/users/** (with JWT validation)

# Swagger/Docs
/api/v1/swagger-ui.html → auth-service:8081/swagger-ui.html
```

## Monitoring

### Check Service Registration

**Eureka Dashboard**: http://localhost:8761

Bạn sẽ thấy:
- API-GATEWAY (1 instance)
- AUTH-SERVICE (1 instance)

### Gateway Routes

```bash
# View all routes
curl http://localhost:8080/actuator/gateway/routes | jq

# View specific route
curl http://localhost:8080/actuator/gateway/routes/auth-service-public | jq
```

### Health Checks

```bash
# Gateway health
curl http://localhost:8080/actuator/health

# Auth Service health (via gateway)
curl http://localhost:8080/actuator/health
```

## Troubleshooting

### Service không register với Eureka

```bash
# Check Eureka logs
tail -f eureka-server.log

# Check auth service logs
tail -f auth-service.log

# Restart auth service
cd auth-service
mvn spring-boot:run
```

### Gateway không forward requests

```bash
# Check gateway logs
tail -f api-gateway.log

# Check routes configuration
curl http://localhost:8080/actuator/gateway/routes
```

### JWT validation fails

1. Check JWT secret match giữa Auth Service và Gateway
2. Check token expiration
3. Check Authorization header format: `Bearer TOKEN`

## Logs

```bash
# View all logs
tail -f eureka-server.log
tail -f auth-service.log
tail -f api-gateway.log

# View specific service logs
tail -f auth-service.log | grep "ERROR"
```

## Stop All Services

```bash
./stop-with-gateway.sh
```

This will stop:
1. API Gateway
2. Auth Service
3. Eureka Server
4. Infrastructure (PostgreSQL, Redis, Kafka)

## Ports Summary

| Service | Port | Protocol |
|---------|------|----------|
| API Gateway | 8080 | HTTP |
| Auth Service | 8081 | HTTP |
| Auth Service gRPC | 9090 | gRPC |
| Eureka Server | 8761 | HTTP |
| PostgreSQL | 5432 | TCP |
| Redis | 6379 | TCP |
| Kafka | 9092 | TCP |

## Production Considerations

1. **Security**: Gateway nên có rate limiting, API key validation
2. **Scaling**: Có thể run multiple instances của Auth Service
3. **Monitoring**: Add distributed tracing (Zipkin/Jaeger)
4. **Caching**: Gateway có thể cache responses
5. **SSL/TLS**: Enable HTTPS trên Gateway
