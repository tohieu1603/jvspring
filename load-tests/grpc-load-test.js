import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// ============================================================
// gRPC ENDPOINT LOAD TEST (via REST wrappers)
// ============================================================
// Tests the internal gRPC communication paths:
//   Order → Cart (gRPC :9085)
//   Order → Inventory (gRPC :9084)
// by hitting the Order Service REST endpoints that trigger gRPC calls
//
// Usage:
//   k6 run grpc-load-test.js
//   k6 run --vus 200 --duration 3m grpc-load-test.js
// ============================================================

const AUTH_URL = __ENV.AUTH_URL || 'http://localhost:8081';
const CART_URL = __ENV.CART_URL || 'http://localhost:8085';
const ORDER_URL = __ENV.ORDER_URL || 'http://localhost:8086';
const INVENTORY_URL = __ENV.INVENTORY_URL || 'http://localhost:8084';

const grpcCartLatency = new Trend('grpc_cart_latency', true);
const grpcInventoryLatency = new Trend('grpc_inventory_latency', true);
const grpcOrderLatency = new Trend('grpc_order_via_grpc_latency', true);
const errorRate = new Rate('error_rate');
const throughput = new Counter('successful_requests');

export const options = {
    scenarios: {
        // Scenario 1: Cart gRPC (high throughput read)
        cart_grpc: {
            executor: 'ramping-vus',
            startVUs: 0,
            stages: [
                { duration: '15s', target: 20 },
                { duration: '1m', target: 100 },
                { duration: '1m', target: 100 },
                { duration: '15s', target: 0 },
            ],
            exec: 'cartGrpcTest',
        },
        // Scenario 2: Inventory gRPC (check + reserve)
        inventory_grpc: {
            executor: 'ramping-vus',
            startVUs: 0,
            stages: [
                { duration: '15s', target: 10 },
                { duration: '1m', target: 50 },
                { duration: '1m', target: 50 },
                { duration: '15s', target: 0 },
            ],
            exec: 'inventoryGrpcTest',
            startTime: '10s', // slight offset
        },
        // Scenario 3: Full order flow (triggers both gRPC calls)
        order_flow: {
            executor: 'constant-arrival-rate',
            rate: 10,              // 10 orders/second
            timeUnit: '1s',
            duration: '2m',
            preAllocatedVUs: 50,
            maxVUs: 100,
            exec: 'orderFlowTest',
            startTime: '30s',
        },
    },
    thresholds: {
        grpc_cart_latency: ['p(95)<200', 'p(99)<500'],           // cart: 95% < 200ms
        grpc_inventory_latency: ['p(95)<300', 'p(99)<800'],      // inventory: 95% < 300ms
        grpc_order_via_grpc_latency: ['p(95)<2000', 'p(99)<5000'], // full order: 95% < 2s
        error_rate: ['rate<0.05'],                                 // < 5% errors
    },
};

// ============================================================
// SHARED: Login helper
// ============================================================
let cachedToken = null;

function getToken() {
    if (cachedToken) return cachedToken;
    const res = http.post(`${AUTH_URL}/api/auth/login`, JSON.stringify({
        username: 'user',
        password: 'user123',
    }), { headers: { 'Content-Type': 'application/json' } });

    if (res.status === 200) {
        const body = res.json();
        cachedToken = body.token || body.accessToken;
    }
    return cachedToken;
}

function authHeaders() {
    const token = getToken();
    return {
        'Content-Type': 'application/json',
        'Authorization': token ? `Bearer ${token}` : '',
    };
}

// ============================================================
// TEST: Cart gRPC throughput
// ============================================================
export function cartGrpcTest() {
    group('Cart gRPC', () => {
        // Add item to cart (triggers REST → DB)
        const addRes = http.post(`${CART_URL}/api/cart/items`, JSON.stringify({
            productId: Math.floor(Math.random() * 100) + 1,
            quantity: 1,
        }), { headers: authHeaders() });

        if (addRes.status >= 200 && addRes.status < 400) {
            throughput.add(1);
            errorRate.add(0);
        } else {
            errorRate.add(1);
        }

        // Get cart (this is what gRPC serves)
        const getRes = http.get(`${CART_URL}/api/cart`, {
            headers: authHeaders(),
        });
        grpcCartLatency.add(getRes.timings.duration);

        check(getRes, {
            'cart get 200': (r) => r.status === 200,
            'cart response < 200ms': (r) => r.timings.duration < 200,
        });

        if (getRes.status >= 200 && getRes.status < 400) {
            throughput.add(1);
            errorRate.add(0);
        } else {
            errorRate.add(1);
        }
    });

    sleep(0.1);
}

// ============================================================
// TEST: Inventory gRPC throughput
// ============================================================
export function inventoryGrpcTest() {
    group('Inventory gRPC', () => {
        const productId = Math.floor(Math.random() * 100) + 1;

        // Check availability (read-heavy, fast)
        const checkRes = http.get(`${INVENTORY_URL}/api/inventory/product/${productId}`, {
            headers: authHeaders(),
        });
        grpcInventoryLatency.add(checkRes.timings.duration);

        check(checkRes, {
            'inventory check 200': (r) => r.status === 200 || r.status === 404,
            'inventory response < 300ms': (r) => r.timings.duration < 300,
        });

        if (checkRes.status >= 200 && checkRes.status < 400) {
            throughput.add(1);
            errorRate.add(0);
        } else {
            errorRate.add(1);
        }
    });

    sleep(0.2);
}

// ============================================================
// TEST: Full order flow (Cart gRPC + Inventory gRPC + Order)
// ============================================================
export function orderFlowTest() {
    const uniqueKey = `k6-${__VU}-${__ITER}-${Date.now()}`;

    group('Order via gRPC', () => {
        const orderRes = http.post(`${ORDER_URL}/api/orders`, JSON.stringify({
            items: [{
                productId: Math.floor(Math.random() * 10) + 1,
                quantity: 1,
                price: 50000,
            }],
            shippingAddress: 'Load Test Address',
            paymentMethod: 'BANK_TRANSFER',
            idempotencyKey: uniqueKey,
        }), { headers: authHeaders() });

        grpcOrderLatency.add(orderRes.timings.duration);

        check(orderRes, {
            'order created': (r) => r.status === 200 || r.status === 201,
            'order response < 2s': (r) => r.timings.duration < 2000,
        });

        if (orderRes.status >= 200 && orderRes.status < 400) {
            throughput.add(1);
            errorRate.add(0);
        } else {
            errorRate.add(1);
        }
    });

    sleep(0.5);
}
