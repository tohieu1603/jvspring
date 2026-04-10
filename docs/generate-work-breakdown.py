#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Tạo file Excel phân công công việc dự án Microservices E-Commerce"""

from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter

OUT = '/Users/admin/HieuTo/Base/microservices-platform/docs/PhanCongCongViec_MicroservicesPlatform.xlsx'

# ─── Styles ───
HEADER_FONT = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
HEADER_FILL = PatternFill(start_color='2E86C1', end_color='2E86C1', fill_type='solid')
PHASE_FILL = PatternFill(start_color='1B4F72', end_color='1B4F72', fill_type='solid')
PHASE_FONT = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
NORMAL_FONT = Font(name='Times New Roman', size=11)
BOLD_FONT = Font(name='Times New Roman', bold=True, size=11)
CENTER = Alignment(horizontal='center', vertical='center', wrap_text=True)
LEFT_WRAP = Alignment(horizontal='left', vertical='center', wrap_text=True)
THIN_BORDER = Border(
    left=Side(style='thin'), right=Side(style='thin'),
    top=Side(style='thin'), bottom=Side(style='thin'))

# Color fills for completion
FILL_100 = PatternFill(start_color='27AE60', end_color='27AE60', fill_type='solid')  # xanh lá
FILL_80 = PatternFill(start_color='82E0AA', end_color='82E0AA', fill_type='solid')
FILL_60 = PatternFill(start_color='F9E79F', end_color='F9E79F', fill_type='solid')   # vàng
FILL_40 = PatternFill(start_color='F5B041', end_color='F5B041', fill_type='solid')   # cam
FILL_20 = PatternFill(start_color='E74C3C', end_color='E74C3C', fill_type='solid')   # đỏ
FILL_0 = PatternFill(start_color='F2F3F4', end_color='F2F3F4', fill_type='solid')    # xám

def pct_fill(pct):
    if pct >= 100: return FILL_100
    if pct >= 80: return FILL_80
    if pct >= 60: return FILL_60
    if pct >= 40: return FILL_40
    if pct >= 20: return FILL_20
    return FILL_0

# ═══════════════════════════════════════════════════════════════════════════
# DATA: [phase_name, [(task_id, task_name, description, assignee, priority,
#        start, end, dependencies, completion%, status, notes)]]
# ═══════════════════════════════════════════════════════════════════════════

PHASES = [
    ('GIAI ĐOẠN 1: THIẾT LẬP HẠ TẦNG & NỀN TẢNG (Tuần 1-2)', [
        ('T-001','Khởi tạo project Maven multi-module','Tạo parent POM, cấu hình Spring Boot 3.4.x, Java 21, các dependency chung','DEV-1','Cao','T1-D1','T1-D2','—',100,'Hoàn thành',''),
        ('T-002','Thiết lập Docker Compose','Cấu hình PostgreSQL (12 instance), Redis, Kafka (KRaft), Elasticsearch, pgAdmin','DEV-1','Cao','T1-D1','T1-D3','—',100,'Hoàn thành','30+ containers'),
        ('T-003','Cấu hình API Gateway','Spring Cloud Gateway, routing rules, CORS, JWT Filter tích hợp','DEV-2','Cao','T1-D2','T1-D5','T-001',100,'Hoàn thành','Port 8080'),
        ('T-004','Thiết lập Kafka cluster','Bitnami Kafka 3.7 KRaft mode, 3 partitions, topic tự tạo','DEV-1','Cao','T1-D3','T1-D5','T-002',100,'Hoàn thành','Không cần Zookeeper'),
        ('T-005','Cấu hình Redis','Redis 7 Alpine, RedisCacheManager, GenericJackson2JsonRedisSerializer','DEV-1','Cao','T1-D3','T1-D4','T-002',100,'Hoàn thành','Port 6379'),
        ('T-006','Cấu hình Elasticsearch','Elasticsearch 8.13, single-node, security tắt cho dev','DEV-1','Trung bình','T1-D4','T1-D5','T-002',100,'Hoàn thành','Port 9200'),
        ('T-007','Thiết lập CI/CD pipeline','Dockerfile cho mỗi service, docker-compose build, health check','DEV-3','Trung bình','T2-D1','T2-D5','T-001, T-002',60,'Đang làm','GitHub Actions'),
    ]),
    ('GIAI ĐOẠN 2: CORE SERVICES - XÁC THỰC & DANH MỤC (Tuần 2-4)', [
        ('T-008','Auth Service - Domain & Entity','User entity, RefreshToken entity, Role enum, Repository','DEV-2','Cao','T2-D1','T2-D3','T-001',100,'Hoàn thành','Hexagonal Architecture'),
        ('T-009','Auth Service - Đăng ký/Đăng nhập','RegisterCommand, LoginCommand, BCrypt hash, JWT generation HS256','DEV-2','Cao','T2-D3','T2-D5','T-008',100,'Hoàn thành','Access 24h, Refresh 7d'),
        ('T-010','Auth Service - Token management','Refresh token, logout, validate, check-permission, check-role','DEV-2','Cao','T3-D1','T3-D3','T-009',100,'Hoàn thành',''),
        ('T-011','Auth Service - Unit test','Test đăng ký, đăng nhập, refresh, RBAC','DEV-2','Trung bình','T3-D3','T3-D5','T-010',70,'Đang làm','JUnit 5 + Mockito'),
        ('T-012','Catalog Service - Domain','Category, Product, ProductVariant entity, ProductAttribute, DomainEvent','DEV-3','Cao','T2-D1','T2-D5','T-001',100,'Hoàn thành','CQRS pattern'),
        ('T-013','Catalog Service - CRUD API','Tạo/sửa/xóa danh mục, sản phẩm, biến thể. Phân trang, lọc','DEV-3','Cao','T3-D1','T3-D5','T-012',100,'Hoàn thành','@Valid DTO'),
        ('T-014','Catalog Service - Redis cache','@Cacheable("products") TTL 5 phút, @CacheEvict khi update/delete','DEV-3','Cao','T4-D1','T4-D2','T-013, T-005',100,'Hoàn thành','RedisConfig.java'),
        ('T-015','Catalog Service - Kafka producer','KafkaDomainEventPublisher: @EventListener(DomainEvent) → catalog-events topic','DEV-3','Cao','T4-D2','T4-D3','T-013, T-004',100,'Hoàn thành','Không sửa domain code'),
        ('T-016','Catalog Service - Unit test','Test CRUD, cache eviction, event publishing','DEV-3','Trung bình','T4-D3','T4-D5','T-014, T-015',50,'Đang làm',''),
    ]),
    ('GIAI ĐOẠN 3: CORE SERVICES - TỒN KHO & GIỎ HÀNG (Tuần 3-5)', [
        ('T-017','Inventory Service - Domain','Inventory entity, ReservationResult, PESSIMISTIC_WRITE lock','DEV-4','Cao','T3-D1','T3-D3','T-001',100,'Hoàn thành','@Version optimistic lock'),
        ('T-018','Inventory Service - API','Check, reserve, release, confirm, add-stock, low-stock endpoints','DEV-4','Cao','T3-D3','T4-D2','T-017',100,'Hoàn thành','@Retryable max 3'),
        ('T-019','Inventory Service - Redis cache','@Cacheable("inventory") 30s, @Cacheable("stock-availability") 15s, @CacheEvict','DEV-4','Cao','T4-D2','T4-D3','T-018, T-005',100,'Hoàn thành',''),
        ('T-020','Inventory Service - Unit test','Test reserve/release race condition, cache eviction','DEV-4','Trung bình','T4-D3','T4-D5','T-019',40,'Đang làm','Test concurrent'),
        ('T-021','Cart Service - Domain & API','Cart, CartItem entity. Thêm/sửa/xóa item, áp dụng voucher, tính tổng','DEV-4','Cao','T4-D1','T5-D2','T-001',100,'Hoàn thành','userId từ JWT'),
        ('T-022','Cart Service - Unit test','Test thêm/xóa item, tính tổng, voucher','DEV-4','Trung bình','T5-D2','T5-D4','T-021',30,'Chưa làm',''),
    ]),
    ('GIAI ĐOẠN 4: CORE SERVICES - ĐƠN HÀNG & THANH TOÁN (Tuần 4-6)', [
        ('T-023','Order Service - Domain','Order, OrderItem entity, OrderStatus enum, Saga orchestrator','DEV-2','Cao','T4-D1','T4-D5','T-001',100,'Hoàn thành','Idempotency key'),
        ('T-024','Order Service - Tạo đơn hàng','Saga: kiểm tra idempotency → lấy cart → reserve inventory → create order → clear cart','DEV-2','Cao','T5-D1','T5-D5','T-023, T-018, T-021',100,'Hoàn thành','Compensating txn'),
        ('T-025','Order Service - Hủy đơn hàng','Release inventory, update status CANCELLED, owner check IDOR','DEV-2','Cao','T6-D1','T6-D2','T-024',100,'Hoàn thành',''),
        ('T-026','Order Service - Kafka producer','OrderEventPublisher: publishOrderPlaced(), publishOrderCancelled() → order-events','DEV-2','Cao','T6-D1','T6-D2','T-024, T-004',100,'Hoàn thành','AsyncConfig thread pool'),
        ('T-027','Order Service - Unit test','Test saga, idempotency, cancel, event publish','DEV-2','Trung bình','T6-D2','T6-D5','T-026',40,'Đang làm',''),
        ('T-028','Payment Service - Domain & API','Payment entity, create/confirm/refund. PaymentStatus enum','DEV-5','Cao','T4-D1','T5-D3','T-001',100,'Hoàn thành',''),
        ('T-029','Payment Service - Kafka producer','PaymentEventPublisher: publishPaymentCompleted() → payment-events','DEV-5','Cao','T5-D3','T5-D5','T-028, T-004',100,'Hoàn thành','AsyncConfig'),
        ('T-030','Payment Service - Unit test','Test create, confirm, event publish','DEV-5','Trung bình','T6-D1','T6-D3','T-029',30,'Chưa làm',''),
    ]),
    ('GIAI ĐOẠN 5: SUPPORTING SERVICES (Tuần 5-7)', [
        ('T-031','User Profile Service','Profile, Address entity. CRUD hồ sơ, thêm/sửa địa chỉ, đặt mặc định','DEV-5','Trung bình','T5-D1','T6-D2','T-001',100,'Hoàn thành','userId từ JWT'),
        ('T-032','Notification Service - Domain & API','Notification entity, CRUD thông báo, đánh dấu đã đọc','DEV-3','Cao','T5-D1','T5-D5','T-001',100,'Hoàn thành',''),
        ('T-033','Notification Service - Kafka consumers','OrderEventConsumer (order-events), PaymentEventConsumer (payment-events). Concurrency=3','DEV-3','Cao','T6-D1','T6-D3','T-032, T-004',100,'Hoàn thành','notification-service-group'),
        ('T-034','Notification Service - CompletableFuture','sendNotification(): email + in-app song song qua CompletableFuture.runAsync(). Join trước update.','DEV-3','Cao','T6-D3','T6-D5','T-033',100,'Hoàn thành','DB trên txn thread'),
        ('T-035','Review Service','Review entity, CRUD đánh giá, average rating, owner check IDOR','DEV-5','Trung bình','T6-D1','T6-D5','T-001',100,'Hoàn thành','1 review/user/product'),
        ('T-036','Voucher Service','Voucher entity, tạo/áp dụng/vô hiệu hóa. PESSIMISTIC_WRITE lock chống race condition','DEV-5','Trung bình','T6-D1','T7-D2','T-001',100,'Hoàn thành','usage_count atomic'),
        ('T-037','Shipping Service','Shipment entity, tạo vận đơn, cập nhật trạng thái, tính phí','DEV-4','Trung bình','T6-D1','T7-D2','T-001',100,'Hoàn thành','PREPARING→SHIPPED→DELIVERED'),
    ]),
    ('GIAI ĐOẠN 6: SEARCH, WISHLIST, FLASH SALE, ANALYTICS (Tuần 6-8)', [
        ('T-038','Search Service - Elasticsearch','SearchApplicationService: indexProduct(), removeProduct() (@Async). Full-text search + filter.','DEV-3','Cao','T6-D1','T7-D2','T-001, T-006',100,'Hoàn thành','BoolQuery.Builder'),
        ('T-039','Search Service - Kafka consumer','ProductEventConsumer: handleCatalogEvent() consume catalog-events. Concurrency=3. AsyncConfig.','DEV-3','Cao','T7-D2','T7-D4','T-038, T-015',100,'Hoàn thành','search-service-group'),
        ('T-040','Search Service - Suggest API','Prefix search trên trường name, tối đa 10 gợi ý','DEV-3','Trung bình','T7-D4','T7-D5','T-038',100,'Hoàn thành',''),
        ('T-041','Wishlist Service','WishlistItem entity, thêm/xóa/xem yêu thích. Unique (userId, productId)','DEV-5','Thấp','T7-D1','T7-D3','T-001',100,'Hoàn thành',''),
        ('T-042','Flash Sale Service - Domain','FlashSale, FlashSaleParticipation entity. SCHEDULED/ACTIVE/ENDED status','DEV-4','Trung bình','T7-D1','T7-D3','T-001',100,'Hoàn thành',''),
        ('T-043','Flash Sale Service - Redis atomic','Redis SET stock khi tạo, DECR khi tham gia. Atomic chống overselling.','DEV-4','Cao','T7-D3','T7-D5','T-042, T-005',100,'Hoàn thành',''),
        ('T-044','Analytics Service - Domain & API','Event entity, OrderStats, RevenueStats. Aggregate query.','DEV-4','Trung bình','T7-D1','T7-D5','T-001',100,'Hoàn thành',''),
        ('T-045','Analytics Service - Kafka consumer','EventStreamConsumer: consume order-events + payment-events. trackEvent(). Concurrency=3.','DEV-4','Cao','T8-D1','T8-D3','T-044, T-004',100,'Hoàn thành','analytics-service-group'),
    ]),
    ('GIAI ĐOẠN 7: TÍCH HỢP, BẢO MẬT & KIỂM THỬ (Tuần 8-10)', [
        ('T-046','Tích hợp Kafka vào docker-compose','Thêm KAFKA_BOOTSTRAP_SERVERS cho catalog-service, search-service. depends_on kafka.','DEV-1','Cao','T8-D1','T8-D2','T-015, T-039, T-045',100,'Hoàn thành',''),
        ('T-047','Tích hợp Redis vào docker-compose','Thêm REDIS_HOST cho inventory-service, catalog-service. depends_on redis.','DEV-1','Cao','T8-D1','T8-D2','T-014, T-019',100,'Hoàn thành',''),
        ('T-048','IDOR security audit','Kiểm tra owner check trên tất cả endpoint: orders, cart, reviews, profiles, wishlist, notifications','DEV-2','Cao','T8-D3','T9-D2','T-024, T-035',80,'Đang làm','userId từ JWT'),
        ('T-049','Race condition testing','Test concurrent reserve inventory, apply voucher, join flash sale. JMeter/Gatling load test.','DEV-4','Cao','T8-D3','T9-D2','T-018, T-036, T-043',50,'Đang làm',''),
        ('T-050','Input validation audit','Kiểm tra @Valid trên tất cả Controller. Thêm @Size, @NotBlank, @Email, @Min, @Max cho DTO.','DEV-5','Trung bình','T9-D1','T9-D3','Tất cả service',60,'Đang làm','Jakarta Validation'),
        ('T-051','Integration test - Order flow','Test end-to-end: đăng nhập → thêm giỏ → tạo đơn → thanh toán → nhận thông báo','DEV-2','Cao','T9-D3','T10-D2','T-024, T-029, T-034',30,'Chưa làm','TestContainers'),
        ('T-052','Integration test - Kafka flow','Test publish/consume: order-events, payment-events, catalog-events end-to-end','DEV-3','Cao','T9-D3','T10-D2','T-026, T-029, T-015',20,'Chưa làm','Embedded Kafka'),
        ('T-053','Performance test','Load test API Gateway 1000 req/s. Redis cache hit rate >= 80%. Kafka lag < 5s.','DEV-1','Trung bình','T10-D1','T10-D5','T-046, T-047',0,'Chưa làm','JMeter/Gatling'),
    ]),
    ('GIAI ĐOẠN 8: TÀI LIỆU & TRIỂN KHAI (Tuần 10-12)', [
        ('T-054','Viết tài liệu đặc tả (.docx)','10 chương + phụ lục, tiếng Việt có dấu, hình minh họa, 110 use case','DEV-1','Cao','T10-D1','T11-D3','Tất cả service',100,'Hoàn thành','generate-spec-document.py'),
        ('T-055','Swagger/OpenAPI documentation','Thêm @Operation, @ApiResponse, @Schema cho tất cả Controller','DEV-5','Trung bình','T10-D1','T11-D2','Tất cả service',40,'Đang làm','SpringDoc OpenAPI'),
        ('T-056','Viết README.md','Hướng dẫn cài đặt, khởi động, cấu trúc project, API overview','DEV-1','Trung bình','T11-D1','T11-D3','T-054',80,'Đang làm',''),
        ('T-057','Deploy staging environment','Docker Compose trên server staging, cấu hình HTTPS, domain','DEV-1','Cao','T11-D3','T12-D3','T-053',0,'Chưa làm',''),
        ('T-058','Security hardening production','Đổi JWT_SECRET, bật HTTPS, CORS production domain, rate limiting, log audit','DEV-2','Cao','T11-D3','T12-D3','T-048, T-050',0,'Chưa làm',''),
        ('T-059','Monitoring & alerting','Spring Actuator + Prometheus + Grafana. Alert Kafka lag, error rate, latency P95.','DEV-1','Trung bình','T12-D1','T12-D5','T-057',0,'Chưa làm',''),
        ('T-060','Bàn giao & demo','Demo luồng đặt hàng end-to-end. Bàn giao tài liệu, source code, docker-compose.','ALL','Cao','T12-D3','T12-D5','Tất cả',0,'Chưa làm',''),
    ]),
]

# ═══════════════════════════════════════════════════════════════════════════

def create_workbook():
    wb = Workbook()

    # ── SHEET 1: Phân công chi tiết ──
    ws = wb.active
    ws.title = 'Phân công công việc'

    headers = ['Mã','Tên công việc','Mô tả chi tiết','Người thực hiện','Ưu tiên',
               'Bắt đầu','Kết thúc','Phụ thuộc','Hoàn thành (%)','Trạng thái','Ghi chú']
    col_widths = [7, 28, 50, 14, 10, 10, 10, 14, 12, 12, 25]

    # Set column widths
    for i, w in enumerate(col_widths, 1):
        ws.column_dimensions[get_column_letter(i)].width = w

    # Header row
    for ci, h in enumerate(headers, 1):
        cell = ws.cell(row=1, column=ci, value=h)
        cell.font = HEADER_FONT; cell.fill = HEADER_FILL
        cell.alignment = CENTER; cell.border = THIN_BORDER

    row = 2
    for phase_name, tasks in PHASES:
        # Phase header row (merged)
        ws.merge_cells(start_row=row, start_column=1, end_row=row, end_column=len(headers))
        cell = ws.cell(row=row, column=1, value=phase_name)
        cell.font = PHASE_FONT; cell.fill = PHASE_FILL
        cell.alignment = LEFT_WRAP; cell.border = THIN_BORDER
        for ci in range(2, len(headers)+1):
            ws.cell(row=row, column=ci).border = THIN_BORDER
            ws.cell(row=row, column=ci).fill = PHASE_FILL
        row += 1

        for task in tasks:
            for ci, val in enumerate(task, 1):
                cell = ws.cell(row=row, column=ci, value=val)
                cell.font = NORMAL_FONT
                cell.alignment = CENTER if ci in (1,4,5,6,7,9,10) else LEFT_WRAP
                cell.border = THIN_BORDER
                # Color completion cell
                if ci == 9:  # completion %
                    cell.fill = pct_fill(val)
                    if val >= 80: cell.font = Font(name='Times New Roman', bold=True, size=11, color='FFFFFF')
                # Bold priority
                if ci == 5 and val == 'Cao':
                    cell.font = Font(name='Times New Roman', bold=True, size=11, color='C0392B')
            row += 1

    # Freeze panes
    ws.freeze_panes = 'A2'
    # Auto filter
    ws.auto_filter.ref = f'A1:K{row-1}'

    # ── SHEET 2: Tổng hợp theo người ──
    ws2 = wb.create_sheet('Theo người thực hiện')
    dev_tasks = {}
    for _, tasks in PHASES:
        for t in tasks:
            dev = t[3]  # assignee
            if dev not in dev_tasks: dev_tasks[dev] = {'total': 0, 'done': 0, 'doing': 0, 'todo': 0, 'tasks': []}
            dev_tasks[dev]['total'] += 1
            if t[8] >= 100: dev_tasks[dev]['done'] += 1
            elif t[8] > 0: dev_tasks[dev]['doing'] += 1
            else: dev_tasks[dev]['todo'] += 1
            dev_tasks[dev]['tasks'].append(t[0])

    h2 = ['Người thực hiện','Tổng task','Hoàn thành','Đang làm','Chưa làm','% Hoàn thành','Danh sách mã task']
    for ci, h in enumerate(h2, 1):
        cell = ws2.cell(row=1, column=ci, value=h)
        cell.font = HEADER_FONT; cell.fill = HEADER_FILL; cell.alignment = CENTER; cell.border = THIN_BORDER
    ws2.column_dimensions['A'].width = 18
    ws2.column_dimensions['B'].width = 10; ws2.column_dimensions['C'].width = 12
    ws2.column_dimensions['D'].width = 12; ws2.column_dimensions['E'].width = 12
    ws2.column_dimensions['F'].width = 14; ws2.column_dimensions['G'].width = 60

    r2 = 2
    for dev in sorted(dev_tasks.keys()):
        info = dev_tasks[dev]
        pct = round(info['done'] / info['total'] * 100) if info['total'] > 0 else 0
        vals = [dev, info['total'], info['done'], info['doing'], info['todo'], f'{pct}%', ', '.join(info['tasks'])]
        for ci, v in enumerate(vals, 1):
            cell = ws2.cell(row=r2, column=ci, value=v)
            cell.font = NORMAL_FONT; cell.alignment = CENTER if ci < 7 else LEFT_WRAP; cell.border = THIN_BORDER
            if ci == 6: cell.fill = pct_fill(pct)
        r2 += 1
    ws2.freeze_panes = 'A2'

    # ── SHEET 3: Tổng hợp theo giai đoạn ──
    ws3 = wb.create_sheet('Theo giai đoạn')
    h3 = ['Giai đoạn','Tổng task','Hoàn thành','Đang làm','Chưa làm','% Hoàn thành','Đánh giá']
    for ci, h in enumerate(h3, 1):
        cell = ws3.cell(row=1, column=ci, value=h)
        cell.font = HEADER_FONT; cell.fill = HEADER_FILL; cell.alignment = CENTER; cell.border = THIN_BORDER
    ws3.column_dimensions['A'].width = 55; ws3.column_dimensions['B'].width = 10
    ws3.column_dimensions['C'].width = 12; ws3.column_dimensions['D'].width = 12
    ws3.column_dimensions['E'].width = 12; ws3.column_dimensions['F'].width = 14; ws3.column_dimensions['G'].width = 30

    r3 = 2
    total_all = 0; done_all = 0
    for phase_name, tasks in PHASES:
        total = len(tasks)
        done = sum(1 for t in tasks if t[8] >= 100)
        doing = sum(1 for t in tasks if 0 < t[8] < 100)
        todo = total - done - doing
        pct = round(done / total * 100) if total > 0 else 0
        total_all += total; done_all += done

        if pct == 100: grade = 'Hoàn thành tốt'
        elif pct >= 80: grade = 'Gần hoàn thành'
        elif pct >= 50: grade = 'Đang tiến triển'
        elif pct > 0: grade = 'Cần đẩy nhanh'
        else: grade = 'Chưa bắt đầu'

        short = phase_name.split('(')[0].strip()
        vals = [short, total, done, doing, todo, f'{pct}%', grade]
        for ci, v in enumerate(vals, 1):
            cell = ws3.cell(row=r3, column=ci, value=v)
            cell.font = NORMAL_FONT; cell.alignment = CENTER if ci > 1 else LEFT_WRAP; cell.border = THIN_BORDER
            if ci == 6: cell.fill = pct_fill(pct)
        r3 += 1

    # Tổng cộng
    pct_total = round(done_all / total_all * 100) if total_all > 0 else 0
    total_doing = sum(sum(1 for t in tasks if 0 < t[8] < 100) for _, tasks in PHASES)
    total_todo = total_all - done_all - total_doing
    vals_total = ['TỔNG CỘNG', total_all, done_all, total_doing, total_todo, f'{pct_total}%', '']
    for ci, v in enumerate(vals_total, 1):
        cell = ws3.cell(row=r3, column=ci, value=v)
        cell.font = BOLD_FONT; cell.alignment = CENTER; cell.border = THIN_BORDER
        cell.fill = PatternFill(start_color='D5F5E3', end_color='D5F5E3', fill_type='solid')
    ws3.freeze_panes = 'A2'

    # ── SHEET 4: Chú giải ──
    ws4 = wb.create_sheet('Chú giải')
    notes = [
        ['Ký hiệu thời gian','Tx-Dy = Tuần x, Ngày y (VD: T3-D2 = Tuần 3, Ngày thứ 2)'],
        ['DEV-1','Backend Lead - Hạ tầng, Docker, CI/CD, tài liệu'],
        ['DEV-2','Backend Developer - Auth, Order, bảo mật'],
        ['DEV-3','Backend Developer - Catalog, Notification, Search'],
        ['DEV-4','Backend Developer - Inventory, Cart, Flash Sale, Analytics'],
        ['DEV-5','Backend Developer - Payment, Review, Voucher, Wishlist, Profile'],
        ['ALL','Tất cả thành viên'],
        ['',''],
        ['Mã màu hoàn thành',''],
        ['100%','Xanh lá đậm - Hoàn thành'],
        ['80-99%','Xanh lá nhạt - Gần xong'],
        ['60-79%','Vàng - Đang tiến triển'],
        ['40-59%','Cam - Cần đẩy nhanh'],
        ['1-39%','Đỏ - Chậm tiến độ'],
        ['0%','Xám - Chưa bắt đầu'],
        ['',''],
        ['Ưu tiên Cao','Bắt buộc hoàn thành đúng hạn, ảnh hưởng đến giai đoạn tiếp theo'],
        ['Ưu tiên Trung bình','Cần hoàn thành nhưng có thể linh hoạt thời gian'],
        ['Ưu tiên Thấp','Có thể hoãn lại nếu cần tập trung vào task ưu tiên cao'],
    ]
    ws4.column_dimensions['A'].width = 25; ws4.column_dimensions['B'].width = 70
    for ri, (a, b) in enumerate(notes, 1):
        ca = ws4.cell(row=ri, column=1, value=a); ca.font = BOLD_FONT; ca.alignment = LEFT_WRAP
        cb = ws4.cell(row=ri, column=2, value=b); cb.font = NORMAL_FONT; cb.alignment = LEFT_WRAP

    wb.save(OUT)
    print(f'HOÀN THÀNH! File: {OUT}')
    return OUT

if __name__ == '__main__':
    create_workbook()
