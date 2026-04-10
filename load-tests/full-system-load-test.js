import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

// ============================================================
// MICROSERVICES PLATFORM - FULL SYSTEM LOAD TEST
// ============================================================
// Usage:
//   k6 run full-system-load-test.js                    # default (50 VUs, 2 min)
//   k6 run --vus 100 --duration 5m full-system-load-test.js  # custom
//   k6 run --env SCENARIO=spike full-system-load-test.js     # spike test
//   k6 run --env SCENARIO=stress full-system-load-test.js    # stress test
//   k6 run --env SCENARIO=soak full-system-load-test.js      # soak test (30 min)
// ============================================================

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080'; // API Gateway
const AUTH_URL = __ENV.AUTH_URL || 'http://localhost:8081';
const CATALOG_URL = __ENV.CATALOG_URL || 'http://localhost:8083';

// Custom metrics
const loginDuration = new Trend('login_duration', true);
const catalogDuration = new Trend('catalog_browse_duration', true);
const cartDuration = new Trend('cart_operation_duration', true);
const orderDuration = new Trend('order_create_duration', true);
const searchDuration = new Trend('search_duration', true);
const errorRate = new Rate('error_rate');
const successfulOrders = new Counter('successful_orders');
const failedRequests = new Counter('failed_requests');

// Scenarios
const scenarios = {
    // Default: gradual ramp-up
    default: {
        stages: [
            { duration: '30s', target: 10 },   // warm up
            { duration: '1m', target: 50 },     // ramp to 50 users
            { duration: '2m', target: 50 },     // stay at 50
            { duration: '30s', target: 100 },   // peak
            { duration: '1m', target: 100 },    // stay at peak
            { duration: '30s', target: 0 },     // ramp down
        ],
    },
    // Spike: sudden traffic burst
    spike: {
        stages: [
            { duration: '30s', target: 10 },
            { duration: '10s', target: 200 },   // sudden spike!
            { duration: '1m', target: 200 },
            { duration: '10s', target: 10 },    // drop back
            { duration: '30s', target: 0 },
        ],
    },
    // Stress: find breaking point
    stress: {
        stages: [
            { duration: '30s', target: 50 },
            { duration: '1m', target: 100 },
            { duration: '1m', target: 200 },
            { duration: '1m', target: 300 },
            { duration: '1m', target: 400 },
            { duration: '1m', target: 500 },    // find limit
            { duration: '30s', target: 0 },
        ],
    },
    // Soak: long-running stability test
    soak: {
        stages: [
            { duration: '1m', target: 50 },
            { duration: '28m', target: 50 },    // 30 min total
            { duration: '1m', target: 0 },
        ],
    },
};

const selectedScenario = __ENV.SCENARIO || 'default';
export const options = {
    stages: scenarios[selectedScenario]?.stages || scenarios.default.stages,
    thresholds: {
        http_req_duration: ['p(95)<2000', 'p(99)<5000'],  // 95% < 2s, 99% < 5s
        error_rate: ['rate<0.1'],                          // < 10% errors
        login_duration: ['p(95)<1000'],                    // login < 1s
        catalog_browse_duration: ['p(95)<500'],            // catalog < 500ms
        cart_operation_duration: ['p(95)<1000'],            // cart ops < 1s
        order_create_duration: ['p(95)<3000'],             // order < 3s
        search_duration: ['p(95)<1000'],                   // search < 1s
    },
};

// ============================================================
// HELPER FUNCTIONS
// ============================================================

function getHeaders(token) {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers['Authorization'] = `Bearer ${token}`;
    return headers;
}

function handleResponse(res, metricTrend, operationName) {
    const success = res.status >= 200 && res.status < 400;
    if (metricTrend) metricTrend.add(res.timings.duration);
    if (!success) {
        failedRequests.add(1);
        errorRate.add(1);
        if (res.status !== 404 && res.status !== 409) {
            console.warn(`${operationName} FAILED: ${res.status} - ${res.body?.substring(0, 200)}`);
        }
    } else {
        errorRate.add(0);
    }
    return { success, body: res.json() || {}, status: res.status };
}

// ============================================================
// TEST SCENARIOS
// ============================================================

export default function () {
    const vuId = __VU;
    const iterationId = __ITER;
    const uniqueId = `${vuId}-${iterationId}-${Date.now()}`;

    // 1. LOGIN
    let token = null;
    group('1. Authentication', () => {
        // Register (first iteration only)
        if (iterationId === 0) {
            const registerRes = http.post(`${AUTH_URL}/api/auth/register`, JSON.stringify({
                username: `loadtest_${vuId}`,
                email: `loadtest_${vuId}@test.com`,
                password: 'Test@123456',
                fullName: `Load Test User ${vuId}`,
            }), { headers: getHeaders() });
            // Ignore 409 (already exists)
        }

        // Login
        const loginRes = http.post(`${AUTH_URL}/api/auth/login`, JSON.stringify({
            username: `loadtest_${vuId}`,
            password: 'Test@123456',
        }), { headers: getHeaders() });

        const result = handleResponse(loginRes, loginDuration, 'Login');
        if (result.success && result.body.token) {
            token = result.body.token;
        } else if (result.success && result.body.accessToken) {
            token = result.body.accessToken;
        }

        check(loginRes, {
            'login status 200': (r) => r.status === 200,
            'has token': () => token !== null,
        });
    });

    if (!token) {
        // Fallback: use default user
        const fallbackRes = http.post(`${AUTH_URL}/api/auth/login`, JSON.stringify({
            username: 'user',
            password: 'user123',
        }), { headers: getHeaders() });
        const fb = handleResponse(fallbackRes, null, 'Fallback Login');
        token = fb.body?.token || fb.body?.accessToken;
        if (!token) return; // can't proceed without auth
    }

    sleep(0.5);

    // 2. BROWSE CATALOG
    let productId = null;
    group('2. Browse Catalog', () => {
        // List products
        const listRes = http.get(`${CATALOG_URL}/api/products?page=0&size=10`, {
            headers: getHeaders(token),
        });
        const listResult = handleResponse(listRes, catalogDuration, 'List Products');

        check(listRes, {
            'catalog returns 200': (r) => r.status === 200,
        });

        // Extract a product ID
        if (listResult.success) {
            const content = listResult.body.content || listResult.body;
            if (Array.isArray(content) && content.length > 0) {
                const randomIdx = Math.floor(Math.random() * content.length);
                productId = content[randomIdx].id;
            }
        }

        // View product detail
        if (productId) {
            const detailRes = http.get(`${CATALOG_URL}/api/products/${productId}`, {
                headers: getHeaders(token),
            });
            handleResponse(detailRes, catalogDuration, 'Product Detail');
            check(detailRes, {
                'product detail 200': (r) => r.status === 200,
            });
        }
    });

    sleep(0.3);

    // 3. SEARCH
    group('3. Search Products', () => {
        const keywords = ['laptop', 'phone', 'shirt', 'book', 'camera', 'headphone'];
        const keyword = keywords[Math.floor(Math.random() * keywords.length)];

        const searchRes = http.get(`${BASE_URL}/api/search/products?keyword=${keyword}&page=0&size=5`, {
            headers: getHeaders(token),
        });
        handleResponse(searchRes, searchDuration, 'Search');
        check(searchRes, {
            'search returns results': (r) => r.status === 200 || r.status === 404,
        });
    });

    sleep(0.3);

    // 4. CART OPERATIONS
    group('4. Cart Operations', () => {
        if (!productId) return;

        // Add to cart
        const addRes = http.post(`${BASE_URL}/api/cart/items`, JSON.stringify({
            productId: productId,
            quantity: Math.floor(Math.random() * 3) + 1,
        }), { headers: getHeaders(token) });
        handleResponse(addRes, cartDuration, 'Add to Cart');

        check(addRes, {
            'add to cart success': (r) => r.status === 200 || r.status === 201,
        });

        // View cart
        const cartRes = http.get(`${BASE_URL}/api/cart`, {
            headers: getHeaders(token),
        });
        handleResponse(cartRes, cartDuration, 'View Cart');
    });

    sleep(0.3);

    // 5. CREATE ORDER (10% of iterations to avoid flooding)
    if (iterationId % 10 === 0 && productId) {
        group('5. Create Order', () => {
            const orderRes = http.post(`${BASE_URL}/api/orders`, JSON.stringify({
                items: [{
                    productId: productId,
                    quantity: 1,
                    price: 100000,
                }],
                shippingAddress: `Load Test Address ${uniqueId}`,
                paymentMethod: 'BANK_TRANSFER',
                idempotencyKey: `loadtest-${uniqueId}`,
            }), { headers: getHeaders(token) });

            const orderResult = handleResponse(orderRes, orderDuration, 'Create Order');
            check(orderRes, {
                'order created': (r) => r.status === 200 || r.status === 201,
            });

            if (orderResult.success) {
                successfulOrders.add(1);
            }
        });
    }

    sleep(0.5);

    // 6. VIEW NOTIFICATIONS (lightweight)
    group('6. Notifications', () => {
        const notifRes = http.get(`${BASE_URL}/api/notifications?page=0&size=5`, {
            headers: getHeaders(token),
        });
        handleResponse(notifRes, null, 'Notifications');
    });

    sleep(Math.random() * 1 + 0.5); // random 0.5-1.5s think time
}

// ============================================================
// SUMMARY REPORT
// ============================================================
export function handleSummary(data) {
    const now = new Date().toISOString().replace(/[:.]/g, '-');
    return {
        'stdout': textSummary(data, { indent: '  ', enableColors: true }),
        [`load-test-report-${now}.json`]: JSON.stringify(data, null, 2),
    };
}

function textSummary(data, opts) {
    // k6 handles this automatically via --summary-trend-stats
    return '';
}
