# Load Testing - Microservices Platform

## Prerequisites
```bash
brew install k6
```

## Quick Start
```bash
cd microservices-platform/load-tests

# 1. Default test (ramp 10→50→100 users, 5.5 min)
k6 run full-system-load-test.js

# 2. Custom VUs
k6 run --vus 200 --duration 3m full-system-load-test.js
```

## Test Scenarios

### Full System Load Test
```bash
# Default: gradual ramp up to 100 users
k6 run full-system-load-test.js

# Spike: sudden 200-user burst
k6 run --env SCENARIO=spike full-system-load-test.js

# Stress: find breaking point (up to 500 users)
k6 run --env SCENARIO=stress full-system-load-test.js

# Soak: 30-minute stability test
k6 run --env SCENARIO=soak full-system-load-test.js
```

### gRPC Load Test
```bash
# Test internal gRPC communication paths
k6 run grpc-load-test.js
```

## What Gets Tested

| Scenario | Endpoints | gRPC Paths |
|----------|-----------|------------|
| Authentication | POST /api/auth/login, /register | - |
| Browse Catalog | GET /api/products | - |
| Search | GET /api/search/products | - |
| Cart Operations | POST/GET /api/cart | Order→Cart gRPC :9085 |
| Create Order | POST /api/orders | Order→Inventory gRPC :9084 |
| Notifications | GET /api/notifications | - |

## Performance Thresholds (auto-fail if exceeded)

| Metric | Target |
|--------|--------|
| Overall p95 latency | < 2s |
| Login p95 | < 1s |
| Catalog browse p95 | < 500ms |
| Cart operation p95 | < 1s |
| Order creation p95 | < 3s |
| Search p95 | < 1s |
| gRPC Cart p95 | < 200ms |
| gRPC Inventory p95 | < 300ms |
| Error rate | < 10% |

## Output
- Console: real-time metrics
- JSON report: `load-test-report-{timestamp}.json`
