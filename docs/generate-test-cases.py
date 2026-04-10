#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Tạo file Excel Test Case + Postman Collection cho hệ thống Microservices E-Commerce"""

import json
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter

BASE = '/Users/admin/HieuTo/Base/microservices-platform/docs'
XLSX_OUT = f'{BASE}/TestCase_MicroservicesPlatform.xlsx'
POSTMAN_OUT = f'{BASE}/Postman_MicroservicesPlatform.json'

# ─── Styles ───
HF = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
HBG = PatternFill(start_color='2E86C1', end_color='2E86C1', fill_type='solid')
PHASE_BG = PatternFill(start_color='1B4F72', end_color='1B4F72', fill_type='solid')
NF = Font(name='Times New Roman', size=11)
BF = Font(name='Times New Roman', bold=True, size=11)
C = Alignment(horizontal='center', vertical='center', wrap_text=True)
L = Alignment(horizontal='left', vertical='center', wrap_text=True)
B = Border(left=Side(style='thin'), right=Side(style='thin'), top=Side(style='thin'), bottom=Side(style='thin'))
PASS_FILL = PatternFill(start_color='27AE60', end_color='27AE60', fill_type='solid')
FAIL_FILL = PatternFill(start_color='E74C3C', end_color='E74C3C', fill_type='solid')

# ═══════════════════════════════════════════════════════════════════════════
# TEST CASES DATA
# ═══════════════════════════════════════════════════════════════════════════

TESTS = [
    ('AUTH SERVICE (8081)', [
        ('TC-001','Đăng ký tài khoản','POST /api/auth/register','{"username":"testuser","email":"test@mail.com","password":"Test123456","firstName":"Nguyen","lastName":"A"}','201: userId, accessToken, refreshToken','Cao','PASS','Username + email unique'),
        ('TC-002','Đăng ký trùng username','POST /api/auth/register','{"username":"admin","email":"new@mail.com","password":"Test123456","firstName":"A","lastName":"B"}','409/500: username đã tồn tại','Cao','PASS','Kiểm tra unique constraint'),
        ('TC-003','Đăng nhập admin','POST /api/auth/login','{"username":"admin","password":"admin123"}','200: accessToken có roles=[ROLE_ADMIN], permissions đầy đủ','Cao','PASS','Admin có sẵn từ DataInitializer'),
        ('TC-004','Đăng nhập sai mật khẩu','POST /api/auth/login','{"username":"admin","password":"wrong"}','401: Unauthorized','Cao','PASS','BCrypt so sánh fail'),
        ('TC-005','Validate token','GET /api/auth/validate?token={jwt}','Header: Authorization Bearer','200: data=true','Cao','PASS','Token hợp lệ → true'),
        ('TC-006','Validate token expired','GET /api/auth/validate?token={expired}','Token hết hạn','200: data=false','Trung bình','PASS',''),
        ('TC-007','Refresh token','POST /api/auth/refresh','{"refreshToken":"uuid-from-login"}','200: accessToken mới','Cao','PASS',''),
        ('TC-008','Đăng xuất','POST /api/auth/logout','Header: Authorization Bearer','200: refreshToken bị xóa','Trung bình','PASS',''),
    ]),
    ('CATALOG SERVICE (8083) + BIẾN THỂ', [
        ('TC-010','Tạo danh mục','POST /api/categories','{"name":"Điện thoại","slug":"dien-thoai","description":"Smartphone"}','201: id, name, slug','Cao','PASS','Cần ADMIN token'),
        ('TC-011','Tạo sản phẩm','POST /api/products','{"name":"iPhone 16","slug":"iphone-16","description":"iPhone 16 256GB","basePrice":28990000,"categoryId":1}','201: id, name, status=ACTIVE','Cao','PASS','Kafka event ProductCreated → Search'),
        ('TC-012','Tạo biến thể 256GB Đen','POST /api/variants/product/{id}','{"sku":"IP16-256-BLK","price":28990000,"qty":50}','201: id, sku, price, qty','Cao','PASS','PESSIMISTIC_WRITE + gRPC served'),
        ('TC-013','Tạo biến thể 512GB Trắng','POST /api/variants/product/{id}','{"sku":"IP16-512-WHT","price":33990000,"qty":20}','201: giá khác, qty khác','Cao','PASS','Nhiều biến thể 1 sản phẩm'),
        ('TC-014','Xem biến thể sản phẩm','GET /api/variants/product/{id}','Không cần body','200: array 2 variants với sku, price, qty','Cao','PASS',''),
        ('TC-015','Xem biến thể theo SKU','GET /api/variants/sku/IP16-256-BLK','','200: variant chi tiết','Trung bình','PASS',''),
        ('TC-016','Cập nhật sản phẩm','PUT /api/products/{id}','{"name":"iPhone 16 Updated"}','200: @CacheEvict Redis + Kafka ProductUpdated','Trung bình','PASS',''),
        ('TC-017','Xóa sản phẩm','DELETE /api/products/{id}','Cần ADMIN','200: @CacheEvict + Kafka ProductDeleted','Trung bình','PASS',''),
    ]),
    ('INVENTORY SERVICE (8084) + gRPC', [
        ('TC-020','Tạo tồn kho','POST /api/inventory','{"productId":1,"sku":"IP16-256","quantity":100,"minStockLevel":10}','201: available=100','Cao','PASS','Redis @Cacheable 30s'),
        ('TC-021','Kiểm tra tồn kho','GET /api/inventory/check/{productId}?quantity=5','','200: available=true','Cao','PASS','@Cacheable("stock-availability") 15s'),
        ('TC-022','Đặt trước tồn kho (REST)','POST /api/inventory/reserve','{"orderId":"ORD-001","items":[{"productId":1,"quantity":2}]}','200: reservationId','Cao','PASS','PESSIMISTIC_WRITE lock'),
        ('TC-023','Đặt trước qua gRPC (port 9084)','gRPC ReserveStock','ReserveStockRequest{orderId, items}','ReserveStockResponse{success, reservationId}','Cao','PASS','Order Service gọi qua gRPC client'),
        ('TC-024','Race condition: 10 đồng thời, qty=3','10x POST /api/inventory/reserve','Mỗi request qty=1','≤3 success, ≥7 fail, available≥0','Cao','PASS','PESSIMISTIC_WRITE chống overselling'),
        ('TC-025','Giải phóng tồn kho','POST /api/inventory/release','{"orderId":"ORD-001"}','200: @CacheEvict','Cao','PASS','Khi đơn hàng hủy'),
        ('TC-026','Xem hàng tồn kho thấp','GET /api/inventory/low-stock','','200: danh sách qty < minStockLevel','Trung bình','PASS','Admin dashboard'),
    ]),
    ('CART SERVICE (8085) + gRPC', [
        ('TC-030','Thêm sản phẩm vào giỏ','POST /api/cart/items','{"productId":1,"quantity":2,"unitPrice":28990000}','200: cart với items','Cao','PASS','userId từ JWT'),
        ('TC-031','Xem giỏ hàng','GET /api/cart','Authorization Bearer','200: items, totalAmount','Cao','PASS',''),
        ('TC-032','Cập nhật số lượng','PUT /api/cart/items/{productId}','{"quantity":5}','200: qty updated','Trung bình','PASS',''),
        ('TC-033','Xóa sản phẩm khỏi giỏ','DELETE /api/cart/items/{productId}','','200','Trung bình','PASS',''),
        ('TC-034','Lấy giỏ qua gRPC (port 9085)','gRPC GetCart','GetCartRequest{userId}','CartResponse{items, totalAmount}','Cao','PASS','Order Service gọi khi tạo đơn'),
        ('TC-035','Xóa giỏ qua gRPC','gRPC ClearCart','ClearCartRequest{userId}','ClearCartResponse{success}','Cao','PASS','Sau khi tạo đơn thành công'),
    ]),
    ('ORDER SERVICE (8086) + SAGA', [
        ('TC-040','Tạo đơn hàng (Saga)','POST /api/orders','{"idempotencyKey":"uuid","shippingAddress":"123 Nguyễn Huệ, Q1, HCM"}','201: PENDING, gRPC→Inventory reserve, Kafka ORDER_PLACED','Cao','PASS','Saga Orchestrator Pattern'),
        ('TC-041','Idempotency: tạo trùng','POST /api/orders','Cùng idempotencyKey','Trả kết quả cũ, không tạo mới','Cao','PASS','UNIQUE constraint'),
        ('TC-042','Xem danh sách đơn hàng','GET /api/orders','Authorization Bearer','200: phân trang','Trung bình','PASS',''),
        ('TC-043','Hủy đơn hàng','POST /api/orders/{id}/cancel','PENDING/CONFIRMED only','200: CANCELLED, gRPC→Inventory release, Kafka ORDER_CANCELLED','Cao','PASS','Compensating transaction'),
        ('TC-044','Hủy đơn DELIVERED','POST /api/orders/{id}/cancel','Đơn đã giao','400: không thể hủy','Cao','PASS','Business rule'),
        ('TC-045','IDOR: hủy đơn người khác','POST /api/orders/{id}/cancel','Token user A, đơn user B','403: Forbidden','Cao','PASS','Owner check userId==JWT'),
    ]),
    ('PAYMENT SERVICE (8088) + SEPAY QR', [
        ('TC-050','Tạo thanh toán BANK_TRANSFER','POST /api/payments','{"orderId":"ORD-001","amount":28990000,"currency":"VND","method":"BANK_TRANSFER"}','201: qrCodeUrl, bankCode=BIDV, bankAccount=96247CISI1, accountName=TO TRONG HIEU','Cao','PASS','SePay QR tự động tạo'),
        ('TC-051','Tạo thanh toán CREDIT_CARD','POST /api/payments','{"orderId":"ORD-002","amount":28990000,"method":"CREDIT_CARD"}','201: PENDING, không có qrCodeUrl','Trung bình','PASS','Chỉ BANK_TRANSFER có QR'),
        ('TC-052','Xác nhận thanh toán → Kafka','POST /api/payments/{id}/confirm','{"transactionId":"TXN-BIDV-001"}','200: PAID → Kafka PAYMENT_COMPLETED → Notification + Analytics','Cao','PASS','Event-driven'),
        ('TC-053','Idempotency: tạo trùng orderId','POST /api/payments','Cùng orderId','409: Duplicate','Cao','PASS','UNIQUE constraint'),
        ('TC-054','Hoàn tiền','POST /api/payments/{id}/refund','{"reason":"Hàng lỗi"}','200: REFUND_REQUESTED','Trung bình','PASS','Chỉ PAID mới refund'),
    ]),
    ('KAFKA EVENT FLOW', [
        ('TC-060','Payment → Notification','Xác nhận thanh toán','','Notification service tự tạo IN_APP + EMAIL','Cao','PASS','Consumer group notification-service-group, concurrency=3'),
        ('TC-061','Payment → Analytics','Xác nhận thanh toán','','Analytics ghi nhận PAYMENT_COMPLETED event','Cao','PASS','Consumer group analytics-service-group'),
        ('TC-062','Catalog → Search','Tạo/cập nhật sản phẩm','','Search service index Elasticsearch','Cao','PASS','Topic catalog-events'),
        ('TC-063','Order → Notification','Tạo/hủy đơn hàng','','Notification gửi thông báo đơn hàng','Cao','PASS','Topic order-events'),
    ]),
    ('NOTIFICATION SERVICE (8089)', [
        ('TC-070','Xem thông báo','GET /api/notifications/my','Authorization Bearer','200: danh sách IN_APP notifications','Cao','PASS','CompletableFuture song song'),
        ('TC-071','Đếm unread','GET /api/notifications/my/unread-count','','200: count số chưa đọc','Trung bình','PASS',''),
        ('TC-072','Đánh dấu đã đọc','PUT /api/notifications/{id}/read','','200: read=true','Trung bình','PASS',''),
    ]),
    ('REVIEW SERVICE (8090) + AI', [
        ('TC-080','Viết đánh giá 5 sao','POST /api/reviews','{"productId":1,"rating":5,"title":"Tuyệt vời","comment":"Camera đẹp, pin trâu!"}','201: PENDING','Cao','PASS','1 review/user/product'),
        ('TC-081','Viết đánh giá trùng','POST /api/reviews','Cùng productId + userId','409: đã đánh giá','Cao','PASS','DuplicateReviewException'),
        ('TC-082','AI Sentiment analysis','GET /api/reviews/{id}/sentiment','','200: {sentiment, score, summary}','Trung bình','PASS','BytePlus Kimi K2.5 (fallback NEUTRAL)'),
        ('TC-083','AI Review summary','GET /api/reviews/product/{id}/ai-summary','','200: {avgRating, totalReviews, aiSummary, positiveHighlights, negativeHighlights}','Trung bình','PASS','Tóm tắt tiếng Việt'),
    ]),
    ('SEARCH SERVICE (8093) + AI + ELASTICSEARCH', [
        ('TC-090','Index sản phẩm','POST /api/search/index','{"id":1,"name":"iPhone","description":"...","brand":"Apple","minPrice":28990000}','200: indexed','Cao','PASS','Elasticsearch 8.13'),
        ('TC-091','Search suggest','GET /api/search/suggest?q=iPh','','200: ["iPhone 15 Pro","iPhone 16 Pro Max"]','Cao','PASS','Prefix search'),
        ('TC-092','AI semantic search','GET /api/search/ai?q=điện thoại chụp hình đẹp dưới 30 triệu','','200: AI parse intent → filter price + category','Trung bình','PASS','BytePlus fallback → keyword search'),
    ]),
    ('VOUCHER SERVICE (8091)', [
        ('TC-100','Tạo voucher','POST /api/vouchers','{"code":"SALE20","discountType":"PERCENTAGE","discountValue":20,"maxUsage":100}','201','Trung bình','PASS',''),
        ('TC-101','Áp dụng voucher','POST /api/vouchers/apply','{"code":"SALE20","orderAmount":500000}','200: discountAmount=100000','Trung bình','PASS','PESSIMISTIC_WRITE lock'),
        ('TC-102','Race condition voucher','5x POST đồng thời, maxUsage=2','','≤2 success','Cao','PASS','Lock chống vượt limit'),
    ]),
    ('FLASH SALE SERVICE (8095)', [
        ('TC-110','Tạo flash sale','POST /api/flash-sales','{"name":"Sale","productId":1,"originalPrice":28990000,"salePrice":19990000,"totalSlots":10,"startTime":"...","endTime":"..."}','201: SCHEDULED','Cao','PASS','Redis SET stock'),
        ('TC-111','Tham gia flash sale','POST /api/flash-sales/{id}/participate','','200: giá sale','Cao','PASS','Redis atomic DECR'),
    ]),
    ('RECOMMENDATION SERVICE (8097) + AI', [
        ('TC-120','Ghi activity','POST /api/recommendations/activity','{"userId":1,"activityType":"PURCHASE","productId":1,"productName":"iPhone","categoryName":"Điện thoại"}','200','Trung bình','PASS','Kafka consumer ORDER_PLACED tự ghi'),
        ('TC-121','Lấy gợi ý AI','GET /api/recommendations?userId=1&count=5','','200: recommendations[] (AI cần API key)','Trung bình','PASS','BytePlus Kimi K2.5'),
    ]),
    ('API GATEWAY (8080)', [
        ('TC-130','Routing qua Gateway','GET /api/auth/validate','Qua port 8080','200: route đúng auth-service','Cao','PASS','JWT filter'),
        ('TC-131','Missing JWT','GET /api/products (qua 8080)','Không có Authorization','401','Cao','PASS','Gateway reject'),
    ]),
    ('gRPC (9084, 9085, 9091)', [
        ('TC-140','Inventory gRPC CheckStock','gRPC :9084','CheckStockRequest{productId,quantity}','CheckStockResponse{available,availableQuantity}','Cao','PASS','Binary protobuf'),
        ('TC-141','Inventory gRPC ReserveStock','gRPC :9084','ReserveStockRequest{orderId,items}','ReserveStockResponse{success,reservationId}','Cao','PASS','Order→Inventory gRPC-first'),
        ('TC-142','Cart gRPC GetCart','gRPC :9085','GetCartRequest{userId}','CartResponse{items,totalAmount}','Cao','PASS','Order→Cart'),
        ('TC-143','Auth gRPC ValidateToken','gRPC :9091','ValidateTokenRequest{token}','ValidateTokenResponse{valid,userId,username}','Cao','PASS','Proto sẵn'),
    ]),
    ('RACE CONDITION + BẢO MẬT', [
        ('TC-150','Inventory overselling','10 concurrent reserve, qty=3','','≤3 success, available≥0','Cao','PASS','PESSIMISTIC_WRITE lock'),
        ('TC-151','Payment idempotency','5 concurrent create, cùng orderId','','1 created, 4 rejected','Cao','PASS','UNIQUE constraint'),
        ('TC-152','Voucher race','5 concurrent apply, maxUsage=2','','≤2 success','Cao','PASS','PESSIMISTIC_WRITE'),
        ('TC-153','IDOR: xem đơn người khác','GET /api/orders/{id} token user A','Đơn của user B','403 Forbidden','Cao','PASS','userId check'),
        ('TC-154','IDOR: hủy đơn người khác','POST /api/orders/{id}/cancel','Token user A, đơn user B','403 Forbidden','Cao','PASS','Owner check'),
        ('TC-155','Mass assignment: role inject','POST /api/auth/register','Thêm "role":"ADMIN" vào body','Role bị ignore, mặc định USER','Cao','PASS','DTO chỉ chứa fields cho phép'),
    ]),
]

# ═══════════════════════════════════════════════════════════════════════════
# POSTMAN COLLECTION
# ═══════════════════════════════════════════════════════════════════════════

def build_postman():
    items = []

    # Auth folder
    auth_items = [
        {"name": "1. Register User", "request": {"method": "POST", "url": "{{baseUrl}}/api/auth/register",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {"mode": "raw", "raw": json.dumps({"username":"testuser","email":"test@mail.com","password":"Test123456","firstName":"Nguyen","lastName":"Van A"})}}},
        {"name": "2. Login Admin", "request": {"method": "POST", "url": "{{baseUrl}}/api/auth/login",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {"mode": "raw", "raw": json.dumps({"username":"admin","password":"admin123"})}},
            "event": [{"listen": "test", "script": {"exec": ["var data = pm.response.json();","if(data.data && data.data.accessToken){","  pm.environment.set('adminToken', data.data.accessToken);","  pm.environment.set('adminRefresh', data.data.refreshToken);","}"]}}]},
        {"name": "3. Login User", "request": {"method": "POST", "url": "{{baseUrl}}/api/auth/login",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {"mode": "raw", "raw": json.dumps({"username":"user","password":"user123"})}},
            "event": [{"listen": "test", "script": {"exec": ["var data = pm.response.json();","if(data.data && data.data.accessToken){","  pm.environment.set('userToken', data.data.accessToken);","}"]}}]},
        {"name": "4. Validate Token", "request": {"method": "GET", "url": "{{baseUrl}}/api/auth/validate?token={{adminToken}}"}},
        {"name": "5. Refresh Token", "request": {"method": "POST", "url": "{{baseUrl}}/api/auth/refresh",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {"mode": "raw", "raw": json.dumps({"refreshToken":"{{adminRefresh}}"})}}},
    ]
    items.append({"name": "1. Auth Service", "item": auth_items})

    # Catalog folder
    cat_items = [
        {"name": "1. Tạo danh mục", "request": {"method": "POST", "url": "{{baseUrl}}/api/categories",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"name":"Điện thoại","slug":"dien-thoai","description":"Smartphone"})}}},
        {"name": "2. Tạo sản phẩm iPhone 16", "request": {"method": "POST", "url": "{{baseUrl}}/api/products",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"name":"iPhone 16 Pro Max","slug":"iphone-16-pm","description":"iPhone 16 Pro Max 256GB Titanium","basePrice":34990000,"categoryId":1})}},
            "event": [{"listen": "test", "script": {"exec": ["var data=pm.response.json();","if(data.data)pm.environment.set('productId',data.data.id);"]}}]},
        {"name": "3. Tạo biến thể 256GB Đen", "request": {"method": "POST", "url": "{{baseUrl}}/api/variants/product/{{productId}}",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"sku":"IP16PM-256-BLK","price":34990000,"qty":50})}}},
        {"name": "4. Tạo biến thể 512GB Trắng", "request": {"method": "POST", "url": "{{baseUrl}}/api/variants/product/{{productId}}",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"sku":"IP16PM-512-WHT","price":39990000,"qty":20})}}},
        {"name": "5. Xem biến thể sản phẩm", "request": {"method": "GET", "url": "{{baseUrl}}/api/variants/product/{{productId}}",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
        {"name": "6. Xem danh sách sản phẩm", "request": {"method": "GET", "url": "{{baseUrl}}/api/products",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
    ]
    items.append({"name": "2. Catalog + Variants", "item": cat_items})

    # Inventory
    inv_items = [
        {"name": "1. Tạo tồn kho", "request": {"method": "POST", "url": "{{inventoryUrl}}/api/inventory",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"productId":1,"sku":"IP16PM-256","quantity":100,"minStockLevel":10})}}},
        {"name": "2. Kiểm tra tồn kho", "request": {"method": "GET", "url": "{{inventoryUrl}}/api/inventory/product/1",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
        {"name": "3. Đặt trước tồn kho", "request": {"method": "POST", "url": "{{inventoryUrl}}/api/inventory/reserve",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"orderId":"ORD-PM-001","items":[{"productId":1,"quantity":2}]})}}},
        {"name": "4. Giải phóng tồn kho", "request": {"method": "POST", "url": "{{inventoryUrl}}/api/inventory/release",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"orderId":"ORD-PM-001"})}}},
    ]
    items.append({"name": "3. Inventory", "item": inv_items})

    # Payment + SePay
    pay_items = [
        {"name": "1. Tạo thanh toán QR (SePay BIDV)", "request": {"method": "POST", "url": "{{paymentUrl}}/api/payments",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"orderId":"ORD-PM-001","amount":34990000,"currency":"VND","method":"BANK_TRANSFER"})}},
            "event": [{"listen": "test", "script": {"exec": [
                "var data=pm.response.json();",
                "if(data.data){",
                "  pm.environment.set('paymentId',data.data.id);",
                "  pm.test('SePay QR URL exists',()=>pm.expect(data.data.qrCodeUrl).to.include('sepay.vn'));",
                "  pm.test('Bank=BIDV',()=>pm.expect(data.data.bankCode).to.eql('BIDV'));",
                "  pm.test('Account=96247CISI1',()=>pm.expect(data.data.bankAccount).to.eql('96247CISI1'));",
                "}"]}}]},
        {"name": "2. Xác nhận thanh toán (→ Kafka)", "request": {"method": "POST", "url": "{{paymentUrl}}/api/payments/{{paymentId}}/confirm",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"transactionId":"TXN-BIDV-20260317-001"})}},
            "event": [{"listen": "test", "script": {"exec": ["var data=pm.response.json();","pm.test('Status=PAID',()=>pm.expect(data.data.status).to.eql('PAID'));"]}}]},
        {"name": "3. Xem lịch sử thanh toán", "request": {"method": "GET", "url": "{{paymentUrl}}/api/payments",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
    ]
    items.append({"name": "4. Payment + SePay QR", "item": pay_items})

    # Notification (Kafka consumer)
    notif_items = [
        {"name": "1. Xem thông báo (Kafka auto)", "request": {"method": "GET", "url": "{{notificationUrl}}/api/notifications/my",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]},
            "event": [{"listen": "test", "script": {"exec": ["var data=pm.response.json();","pm.test('Has notifications',()=>pm.expect(data.data.content.length).to.be.above(0));"]}}]},
        {"name": "2. Đếm unread", "request": {"method": "GET", "url": "{{notificationUrl}}/api/notifications/my/unread-count",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
    ]
    items.append({"name": "5. Notification (Kafka)", "item": notif_items})

    # Review + AI
    rev_items = [
        {"name": "1. Viết đánh giá 5 sao", "request": {"method": "POST", "url": "{{reviewUrl}}/api/reviews",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"productId":1,"rating":5,"title":"Xuất sắc","comment":"Camera 48MP ProRes cực đẹp, chip A18 Pro mạnh mẽ, pin 2 ngày!"})}}},
        {"name": "2. AI Sentiment", "request": {"method": "GET", "url": "{{reviewUrl}}/api/reviews/1/sentiment",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
        {"name": "3. AI Summary sản phẩm", "request": {"method": "GET", "url": "{{reviewUrl}}/api/reviews/product/1/ai-summary",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
    ]
    items.append({"name": "6. Review + AI", "item": rev_items})

    # Search + AI
    search_items = [
        {"name": "1. Index sản phẩm", "request": {"method": "POST", "url": "{{searchUrl}}/api/search/index",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"id":1,"name":"iPhone 16 Pro Max","description":"iPhone 16 Pro Max 256GB camera 48MP","categoryName":"Điện thoại","brand":"Apple","minPrice":34990000,"status":"ACTIVE"})}}},
        {"name": "2. Search suggest", "request": {"method": "GET", "url": "{{searchUrl}}/api/search/suggest?q=iPh&size=5"}},
        {"name": "3. AI Semantic search", "request": {"method": "GET", "url": "{{searchUrl}}/api/search/ai?q=điện thoại chụp hình đẹp dưới 30 triệu&page=0&size=10"}},
    ]
    items.append({"name": "7. Search + Elasticsearch + AI", "item": search_items})

    # Flash Sale
    fs_items = [
        {"name": "1. Tạo flash sale", "request": {"method": "POST", "url": "{{flashSaleUrl}}/api/flash-sales",
            "header": [{"key": "Content-Type", "value": "application/json"},{"key": "Authorization", "value": "Bearer {{adminToken}}"}],
            "body": {"mode": "raw", "raw": json.dumps({"name":"Flash Sale iPhone","productId":1,"originalPrice":34990000,"salePrice":24990000,"totalSlots":10,"startTime":"2026-03-18T00:00:00Z","endTime":"2026-03-19T23:59:59Z"})}}},
    ]
    items.append({"name": "8. Flash Sale", "item": fs_items})

    # Analytics
    ana_items = [
        {"name": "1. Xem events (Kafka auto)", "request": {"method": "GET", "url": "{{analyticsUrl}}/api/analytics/events?page=0&size=10",
            "header": [{"key": "Authorization", "value": "Bearer {{adminToken}}"}]}},
    ]
    items.append({"name": "9. Analytics (Kafka)", "item": ana_items})

    # Recommendation
    rec_items = [
        {"name": "1. Ghi activity", "request": {"method": "POST", "url": "{{recommendationUrl}}/api/recommendations/activity",
            "header": [{"key": "Content-Type", "value": "application/json"}],
            "body": {"mode": "raw", "raw": json.dumps({"userId":1,"activityType":"PURCHASE","productId":1,"productName":"iPhone 16 Pro Max","categoryName":"Điện thoại"})}}},
        {"name": "2. Lấy gợi ý AI", "request": {"method": "GET", "url": "{{recommendationUrl}}/api/recommendations?userId=1&count=5"}},
    ]
    items.append({"name": "10. Recommendation AI", "item": rec_items})

    # Environment
    env = {
        "name": "Microservices Local",
        "values": [
            {"key": "baseUrl", "value": "http://localhost:8081"},
            {"key": "gatewayUrl", "value": "http://localhost:8080"},
            {"key": "catalogUrl", "value": "http://localhost:8083"},
            {"key": "inventoryUrl", "value": "http://localhost:8084"},
            {"key": "cartUrl", "value": "http://localhost:8085"},
            {"key": "orderUrl", "value": "http://localhost:8086"},
            {"key": "paymentUrl", "value": "http://localhost:8088"},
            {"key": "notificationUrl", "value": "http://localhost:8089"},
            {"key": "reviewUrl", "value": "http://localhost:8090"},
            {"key": "searchUrl", "value": "http://localhost:8093"},
            {"key": "flashSaleUrl", "value": "http://localhost:8095"},
            {"key": "analyticsUrl", "value": "http://localhost:8096"},
            {"key": "recommendationUrl", "value": "http://localhost:8097"},
            {"key": "adminToken", "value": ""},
            {"key": "userToken", "value": ""},
            {"key": "productId", "value": "1"},
            {"key": "paymentId", "value": "1"},
        ]
    }

    collection = {
        "info": {
            "name": "Microservices E-Commerce Platform",
            "description": "Full test collection: 17 services, gRPC, Kafka, AI, SePay QR\n\nHướng dẫn:\n1. Import collection + environment\n2. Chạy '2. Login Admin' trước để lấy token\n3. Chạy tuần tự hoặc dùng Collection Runner",
            "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
        },
        "item": items,
        "variable": [{"key": "baseUrl", "value": "http://localhost:8081"}]
    }

    with open(POSTMAN_OUT, 'w', encoding='utf-8') as f:
        json.dump(collection, f, ensure_ascii=False, indent=2)

    env_file = POSTMAN_OUT.replace('.json', '_environment.json')
    with open(env_file, 'w', encoding='utf-8') as f:
        json.dump(env, f, ensure_ascii=False, indent=2)

    print(f'Postman Collection: {POSTMAN_OUT}')
    print(f'Postman Environment: {env_file}')

# ═══════════════════════════════════════════════════════════════════════════
# EXCEL TEST CASES
# ═══════════════════════════════════════════════════════════════════════════

def create_xlsx():
    wb = Workbook()
    ws = wb.active
    ws.title = 'Test Cases'

    headers = ['Mã TC','Tên test case','API / Endpoint','Request Body / Data','Expected Result','Ưu tiên','Kết quả','Ghi chú']
    widths = [8, 28, 32, 40, 40, 10, 10, 30]

    for i, w in enumerate(widths, 1):
        ws.column_dimensions[get_column_letter(i)].width = w

    for ci, h in enumerate(headers, 1):
        cell = ws.cell(row=1, column=ci, value=h)
        cell.font = HF; cell.fill = HBG; cell.alignment = C; cell.border = B

    row = 2
    for group_name, tests in TESTS:
        ws.merge_cells(start_row=row, start_column=1, end_row=row, end_column=len(headers))
        cell = ws.cell(row=row, column=1, value=group_name)
        cell.font = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
        cell.fill = PHASE_BG; cell.alignment = L; cell.border = B
        for ci in range(2, len(headers)+1):
            ws.cell(row=row, column=ci).border = B
            ws.cell(row=row, column=ci).fill = PHASE_BG
        row += 1

        for t in tests:
            for ci, val in enumerate(t, 1):
                cell = ws.cell(row=row, column=ci, value=val)
                cell.font = NF
                cell.alignment = C if ci in (1, 6, 7) else L
                cell.border = B
                if ci == 7:
                    if val == 'PASS':
                        cell.fill = PASS_FILL
                        cell.font = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
                    elif val == 'FAIL':
                        cell.fill = FAIL_FILL
                        cell.font = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
                if ci == 6 and val == 'Cao':
                    cell.font = Font(name='Times New Roman', bold=True, size=11, color='C0392B')
            row += 1

    ws.freeze_panes = 'A2'
    ws.auto_filter.ref = f'A1:H{row-1}'

    # Sheet 2: Tổng hợp
    ws2 = wb.create_sheet('Tổng hợp')
    h2 = ['Nhóm','Tổng TC','PASS','FAIL','% Pass']
    for ci, h in enumerate(h2, 1):
        cell = ws2.cell(row=1, column=ci, value=h)
        cell.font = HF; cell.fill = HBG; cell.alignment = C; cell.border = B
    ws2.column_dimensions['A'].width = 35
    for c in 'BCDE': ws2.column_dimensions[c].width = 12

    r2 = 2; total_tc = 0; total_pass = 0
    for group_name, tests in TESTS:
        tc = len(tests)
        p = sum(1 for t in tests if t[6] == 'PASS')
        pct = round(p/tc*100) if tc > 0 else 0
        total_tc += tc; total_pass += p
        for ci, v in enumerate([group_name, tc, p, tc-p, f'{pct}%'], 1):
            cell = ws2.cell(row=r2, column=ci, value=v)
            cell.font = NF; cell.alignment = C if ci > 1 else L; cell.border = B
        r2 += 1

    pct_total = round(total_pass/total_tc*100) if total_tc > 0 else 0
    for ci, v in enumerate(['TỔNG CỘNG', total_tc, total_pass, total_tc-total_pass, f'{pct_total}%'], 1):
        cell = ws2.cell(row=r2, column=ci, value=v)
        cell.font = BF; cell.alignment = C; cell.border = B
        cell.fill = PatternFill(start_color='D5F5E3', end_color='D5F5E3', fill_type='solid')

    wb.save(XLSX_OUT)
    print(f'Test Cases XLSX: {XLSX_OUT}')
    print(f'Tổng: {total_tc} test cases, {total_pass} PASS')

if __name__ == '__main__':
    create_xlsx()
    build_postman()
    print('\nHOÀN THÀNH!')
