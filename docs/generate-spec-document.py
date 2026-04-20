#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Generator for Microservices Platform Specification Document (.docx)
Reflects the current codebase with 16 services and the JWT permissions refactor
(permissions resolved via Redis + Caffeine cache instead of embedded in JWT).
"""

from docx import Document
from docx.shared import Pt, Inches, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
from datetime import datetime
import os


class SpecDocumentGenerator:
    def __init__(self):
        self.doc = Document()
        self.table_counters = {}
        self.figure_counters = {}
        self.setup_page_format()
        self.setup_styles()

    # ========== SETUP ==========

    def setup_page_format(self):
        s = self.doc.sections[0]
        s.page_height = Cm(29.7)
        s.page_width = Cm(21.0)
        s.top_margin = Cm(2.5)
        s.bottom_margin = Cm(2.5)
        s.left_margin = Cm(3.0)
        s.right_margin = Cm(2.0)

    def setup_styles(self):
        styles = self.doc.styles
        for name, size, bold in [('Heading 1', 16, True), ('Heading 2', 14, True), ('Heading 3', 13, True)]:
            s = styles[name]
            s.font.name = 'Times New Roman'
            s.font.size = Pt(size)
            s.font.bold = bold
            s.font.color.rgb = RGBColor(0, 0, 0)
            s.paragraph_format.space_before = Pt(12 if size == 16 else 8)
            s.paragraph_format.space_after = Pt(6)
            s.paragraph_format.keep_with_next = True
            if size == 16:
                s.paragraph_format.page_break_before = True
        n = styles['Normal']
        n.font.name = 'Times New Roman'
        n.font.size = Pt(12)
        n.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
        n.paragraph_format.space_after = Pt(6)

    # ========== HELPERS ==========

    def add_page_number(self):
        footer = self.doc.sections[0].footer
        p = footer.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run()
        for tag, attrs in [('w:fldChar', {'w:fldCharType': 'begin'}),
                           ('w:instrText', {'xml:space': 'preserve'}),
                           ('w:fldChar', {'w:fldCharType': 'end'})]:
            e = OxmlElement(tag)
            for k, v in attrs.items():
                e.set(qn(k), v)
            if tag == 'w:instrText':
                e.text = "PAGE"
            r._r.append(e)
        r.font.name = 'Times New Roman'
        r.font.size = Pt(11)

    def _shd(self, element, color):
        shd = OxmlElement('w:shd')
        shd.set(qn('w:fill'), color)
        shd.set(qn('w:val'), 'clear')
        element.get_or_add_tcPr().append(shd)

    def table_caption(self, ch, text):
        """Caption with proper Vietnamese diacritics (Bảng)."""
        if ch not in self.table_counters:
            self.table_counters[ch] = 0
        self.table_counters[ch] += 1
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f"Bảng {ch}.{self.table_counters[ch]}: {text}")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.font.italic = True

    def figure_caption(self, ch, text):
        """Caption with proper Vietnamese diacritics (Hình)."""
        if ch not in self.figure_counters:
            self.figure_counters[ch] = 0
        self.figure_counters[ch] += 1
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f"Hình {ch}.{self.figure_counters[ch]}: {text}")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.font.italic = True

    def styled_table(self, headers, rows, widths=None):
        t = self.doc.add_table(rows=1 + len(rows), cols=len(headers))
        t.style = 'Table Grid'
        if widths:
            for i, w in enumerate(widths):
                for row in t.rows:
                    row.cells[i].width = Cm(w)
        for i, h in enumerate(headers):
            c = t.rows[0].cells[i]
            c.text = h
            c.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
            r = c.paragraphs[0].runs[0]
            r.font.name = 'Times New Roman'
            r.font.size = Pt(11)
            r.font.bold = True
            r.font.color.rgb = RGBColor(255, 255, 255)
            self._shd(c._element, '1F3864')
        for ri, rd in enumerate(rows):
            for ci, cd in enumerate(rd):
                c = t.rows[ri + 1].cells[ci]
                c.text = str(cd)
                r = c.paragraphs[0].runs[0]
                r.font.name = 'Times New Roman'
                r.font.size = Pt(11)
                if ci == 0:
                    c.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
                if ri % 2 == 1:
                    self._shd(c._element, 'F2F2F2')
        return t

    def body(self, text, bold=False):
        p = self.doc.add_paragraph()
        r = p.add_run(text)
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.bold = bold
        return p

    def bullets(self, items):
        for item in items:
            p = self.doc.add_paragraph(style='List Bullet')
            r = p.add_run(item)
            r.font.name = 'Times New Roman'
            r.font.size = Pt(12)

    def numbers(self, items):
        for item in items:
            p = self.doc.add_paragraph(style='List Number')
            r = p.add_run(item)
            r.font.name = 'Times New Roman'
            r.font.size = Pt(12)

    def code(self, text):
        p = self.doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(1)
        r = p.add_run(text)
        r.font.name = 'Consolas'
        r.font.size = Pt(10)
        shd = OxmlElement('w:shd')
        shd.set(qn('w:fill'), 'F5F5F5')
        shd.set(qn('w:val'), 'clear')
        p._element.get_or_add_pPr().append(shd)

    def h1(self, text):
        self.doc.add_heading(text, level=1)

    def h2(self, text):
        self.doc.add_heading(text, level=2)

    def h3(self, text):
        self.doc.add_heading(text, level=3)

    # ========== COVER PAGE ==========

    def add_cover_page(self):
        for _ in range(3):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('TÀI LIỆU ĐẶC TẢ DỰ ÁN')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(16)
        r.bold = True
        self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('HỆ THỐNG THƯƠNG MẠI ĐIỆN TỬ\nKIẾN TRÚC MICROSERVICES')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(20)
        r.bold = True
        r.font.color.rgb = RGBColor(31, 56, 100)
        self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('Microservices E-Commerce Platform')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(14)
        r.italic = True
        for _ in range(3):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('Phiên bản: 2.0\nCông nghệ: Spring Boot 3.5.8 | Spring Cloud 2024.0.0 | Java 21')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        for _ in range(4):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f'Ngày cập nhật: {datetime.now().strftime("%d/%m/%Y")}')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.italic = True
        self.doc.add_page_break()

    # ========== TOC ==========

    def _toc_entry(self, text, level=1, bold=False):
        p = self.doc.add_paragraph()
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.left_indent = Cm(1.0 * (level - 1))
        tab_stops = p.paragraph_format.tab_stops
        tab_stops.add_tab_stop(Cm(14.0), alignment=2, leader=2)
        r = p.add_run(text)
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12) if level == 1 else Pt(11)
        r.bold = bold

    def add_toc(self):
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(12)
        r = p.add_run('MỤC LỤC')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(16)
        r.bold = True

        toc = [
            (1, True,  'LỊCH SỬ PHIÊN BẢN'),
            (1, True,  'BẢNG CHÚ THÍCH THUẬT NGỮ VÀ VIẾT TẮT'),
            (1, True,  'CHƯƠNG 1: TỔNG QUAN DỰ ÁN'),
            (2, False, '1.1. Giới thiệu'),
            (2, False, '1.2. Mục tiêu dự án'),
            (2, False, '1.3. Phạm vi dự án'),
            (2, False, '1.4. Đối tượng sử dụng'),
            (2, False, '1.5. Cấu trúc tài liệu'),
            (1, True,  'CHƯƠNG 2: KIẾN TRÚC HỆ THỐNG'),
            (2, False, '2.1. Kiến trúc tổng thể'),
            (2, False, '2.2. Mô hình kiến trúc Hexagonal & DDD'),
            (2, False, '2.3. Pattern CQRS'),
            (2, False, '2.4. Topology hệ thống (16 services)'),
            (2, False, '2.5. Công nghệ sử dụng'),
            (1, True,  'CHƯƠNG 3: ĐẶC TẢ YÊU CẦU'),
            (2, False, '3.1. Yêu cầu chức năng theo module'),
            (2, False, '3.2. Yêu cầu phi chức năng'),
            (1, True,  'CHƯƠNG 4: USE CASE'),
            (2, False, '4.1. Danh sách Actor'),
            (2, False, '4.2. Tổng hợp Use Case'),
            (2, False, '4.3. Chi tiết Use Case tiêu biểu'),
            (1, True,  'CHƯƠNG 5: THIẾT KẾ CƠ SỞ DỮ LIỆU'),
            (2, False, '5.1. Tổng quan CSDL'),
            (2, False, '5.2. Auth Service Database'),
            (2, False, '5.3. Catalog Service Database'),
            (2, False, '5.4. Business Services Database'),
            (2, False, '5.5. Chỉ mục (Indexes)'),
            (1, True,  'CHƯƠNG 6: THIẾT KẾ API'),
            (2, False, '6.1. Quy ước chung'),
            (2, False, '6.2. Auth Service API'),
            (2, False, '6.3. Catalog Service API'),
            (2, False, '6.4. Business Services API'),
            (1, True,  'CHƯƠNG 7: LUỒNG XỬ LÝ'),
            (2, False, '7.1. Luồng đăng ký tài khoản'),
            (2, False, '7.2. Luồng đăng nhập'),
            (2, False, '7.3. Luồng xử lý request qua Gateway'),
            (2, False, '7.4. Luồng phân giải permission qua Redis cache'),
            (2, False, '7.5. Luồng thu hồi token (revoke)'),
            (1, True,  'CHƯƠNG 8: GIAO TIẾP GIỮA CÁC SERVICE'),
            (2, False, '8.1. Tổng quan'),
            (2, False, '8.2. Ma trận giao tiếp'),
            (2, False, '8.3. gRPC Service Definitions'),
            (1, True,  'CHƯƠNG 9: BẢO MẬT'),
            (2, False, '9.1. Tổng quan bảo mật nhiều lớp'),
            (2, False, '9.2. JWT (JSON Web Token)'),
            (2, False, '9.3. RBAC + Redis Permission Cache'),
            (2, False, '9.4. Gateway Security Filter'),
            (2, False, '9.5. Token Revocation (4-layer validation)'),
            (2, False, '9.6. Circuit Breaker & Rate Limiting'),
            (2, False, '9.7. Các biện pháp bảo mật khác'),
            (1, True,  'CHƯƠNG 10: KIỂM THỬ'),
            (2, False, '10.1. Chiến lược kiểm thử'),
            (2, False, '10.2. Unit Test'),
            (2, False, '10.3. Integration Test'),
            (2, False, '10.4. Coverage và chất lượng'),
            (1, True,  'CHƯƠNG 11: GIÁM SÁT VÀ VẬN HÀNH'),
            (2, False, '11.1. Structured Logging'),
            (2, False, '11.2. Metrics với Prometheus'),
            (2, False, '11.3. Dashboard Grafana'),
            (2, False, '11.4. Health Check & Actuator'),
            (1, True,  'CHƯƠNG 12: TRIỂN KHAI'),
            (2, False, '12.1. Docker Compose'),
            (2, False, '12.2. Biến môi trường'),
            (2, False, '12.3. Các lệnh khởi động'),
            (2, False, '12.4. Dự kiến: Kubernetes (K8s)'),
            (2, False, '12.5. Dự kiến: CI/CD Pipeline'),
            (1, True,  'CHƯƠNG 13: LỘ TRÌNH PHÁT TRIỂN'),
            (2, False, '13.1. Hiện trạng triển khai'),
            (2, False, '13.2. Công nghệ dự kiến bổ sung'),
            (2, False, '13.3. Lộ trình theo giai đoạn'),
            (1, True,  'PHỤ LỤC'),
            (2, False, 'A. Danh sách URL truy cập'),
            (2, False, 'B. Cấu hình mẫu'),
        ]

        for level, bold, text in toc:
            self._toc_entry(text, level, bold)

        self.doc.add_page_break()

    # ========== VERSION HISTORY ==========

    def add_version_history(self):
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(12)
        r = p.add_run('LỊCH SỬ PHIÊN BẢN')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(16)
        r.bold = True

        self.styled_table(
            ['Phiên bản', 'Ngày', 'Tác giả', 'Mô tả thay đổi'],
            [
                ['1.0', '11/02/2026', 'Dev Team',
                 'Khởi tạo tài liệu với 11 chương, mô tả 5 service cốt lõi.'],
                ['1.1', '15/03/2026', 'Dev Team',
                 'Bổ sung Inventory, Cart, Order, Payment, Shipping, Notification Service.'],
                ['1.2', '28/03/2026', 'Dev Team',
                 'Bổ sung Review, Wishlist, Voucher, Flash Sale, Analytics, Search, Recommendation, User Profile Service.'],
                ['2.0', datetime.now().strftime('%d/%m/%Y'), 'Dev Team',
                 'Cập nhật toàn diện: refactor JWT (permissions qua Redis cache), thêm chương Kiểm thử, Giám sát, sửa mô tả 16 services, cập nhật sơ đồ topology.'],
            ]
        )
        self.doc.add_page_break()

    # ========== GLOSSARY ==========

    def add_glossary(self):
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(12)
        r = p.add_run('BẢNG CHÚ THÍCH THUẬT NGỮ VÀ VIẾT TẮT')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(16)
        r.bold = True

        self.body('Tài liệu sử dụng các thuật ngữ và từ viết tắt sau đây. Người đọc cần nắm rõ các khái niệm này trước khi đọc các chương tiếp theo.')

        self.body('1. Thuật ngữ kỹ thuật', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'API', 'Application Programming Interface',
                 'Giao diện lập trình ứng dụng, cho phép các hệ thống giao tiếp với nhau.'],
                ['2', 'API Gateway', '-',
                 'Điểm vào duy nhất của hệ thống, tiếp nhận mọi request từ client và định tuyến đến service tương ứng.'],
                ['3', 'REST / RESTful', 'Representational State Transfer',
                 'Kiến trúc API sử dụng HTTP methods (GET, POST, PUT, DELETE) để thao tác tài nguyên.'],
                ['4', 'gRPC', 'Google Remote Procedure Call',
                 'Giao thức giao tiếp hiệu năng cao sử dụng HTTP/2 và Protobuf, dùng cho giao tiếp nội bộ giữa services.'],
                ['5', 'Protobuf', 'Protocol Buffers',
                 'Định dạng serialize dữ liệu nhị phân của Google, nhỏ gọn và nhanh hơn JSON.'],
                ['6', 'JWT', 'JSON Web Token',
                 'Chuẩn xác thực không trạng thái (stateless), token được ký số và chứa thông tin định danh.'],
                ['7', 'RBAC', 'Role-Based Access Control',
                 'Mô hình phân quyền dựa trên vai trò: User → Role → Permission.'],
                ['8', 'BCrypt', '-',
                 'Thuật toán băm mật khẩu một chiều, không thể giải mã ngược.'],
                ['9', 'HS256', 'HMAC-SHA-256',
                 'Thuật toán ký JWT token sử dụng khóa đối xứng 256-bit.'],
                ['10', 'Caffeine', '-',
                 'Thư viện cache in-memory hiệu năng cao cho Java, dùng làm lớp cache cục bộ.'],
                ['11', 'jti', 'JWT ID',
                 'Claim trong JWT chứa mã định danh duy nhất của token, dùng cho blacklist.'],
                ['12', 'tokenVersion', '-',
                 'Cơ chế version của token, cho phép thu hồi toàn bộ token của user bằng cách tăng version.'],
            ]
        )

        self.body('2. Thuật ngữ kiến trúc', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'Microservices', '-',
                 'Kiến trúc chia hệ thống thành các service nhỏ, độc lập, có thể triển khai riêng.'],
                ['2', 'CQRS', 'Command Query Responsibility Segregation',
                 'Pattern phân tách luồng ghi (Command) và đọc (Query) dữ liệu.'],
                ['3', 'DDD', 'Domain-Driven Design',
                 'Phương pháp thiết kế phần mềm tập trung vào mô hình nghiệp vụ (domain model).'],
                ['4', 'Hexagonal', 'Ports & Adapters',
                 'Kiến trúc tách biệt domain logic khỏi infrastructure, giao tiếp qua port/adapter.'],
                ['5', 'Aggregate', '-',
                 'Nhóm các entity và value object được xử lý như một đơn vị thống nhất (DDD).'],
                ['6', 'Value Object', '-',
                 'Đối tượng bất biến (immutable), được xác định bởi giá trị chứ không phải identity.'],
                ['7', 'Repository', '-',
                 'Pattern cung cấp giao diện truy xuất dữ liệu, ẩn đi chi tiết persistence.'],
                ['8', 'Circuit Breaker', '-',
                 'Cơ chế ngắt mạch: khi service lỗi liên tục, tạm dừng gọi để tránh cascading failure.'],
                ['9', 'Service Discovery', '-',
                 'Cơ chế tự động phát hiện và đăng ký các service trong hệ thống phân tán.'],
                ['10', 'Event-Driven', '-',
                 'Kiến trúc giao tiếp qua sự kiện, các service lắng nghe và phản hồi event.'],
                ['11', 'Saga Pattern', '-',
                 'Pattern quản lý transaction phân tán qua chuỗi event giữa nhiều service.'],
            ]
        )

        self.body('3. Thuật ngữ sản phẩm', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'SPU', 'Standard Product Unit',
                 'Đơn vị sản phẩm chuẩn – đại diện cho một sản phẩm (VD: "Áo thun Nike").'],
                ['2', 'SKU', 'Stock Keeping Unit',
                 'Đơn vị quản lý kho – biến thể của sản phẩm (VD: "Áo thun Nike - Đỏ - Size L").'],
                ['3', 'Slug', '-',
                 'Chuỗi URL-friendly tạo từ tên sản phẩm (VD: "ao-thun-nike-abc123").'],
                ['4', 'Variant', '-',
                 'Biến thể sản phẩm, là một SKU cụ thể với thuộc tính riêng (màu, size, giá).'],
                ['5', 'Attribute', '-',
                 'Thuộc tính sản phẩm (VD: Màu sắc, Kích cỡ, Chất liệu).'],
                ['6', 'Flash Sale', '-',
                 'Chương trình khuyến mãi giảm giá mạnh trong thời gian ngắn, số lượng giới hạn.'],
                ['7', 'Voucher', '-',
                 'Phiếu giảm giá áp dụng cho đơn hàng theo điều kiện nhất định.'],
                ['8', 'Wishlist', '-',
                 'Danh sách sản phẩm yêu thích mà user đánh dấu để mua sau.'],
            ]
        )

        self.body('4. Thuật ngữ hạ tầng', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'Docker', '-',
                 'Nền tảng đóng gói ứng dụng vào container để triển khai nhất quán.'],
                ['2', 'K8s', 'Kubernetes',
                 'Hệ thống điều phối container, tự động scale, deploy, quản lý.'],
                ['3', 'CI/CD', 'Continuous Integration / Continuous Deployment',
                 'Quy trình tự động: build, test, deploy code liên tục.'],
                ['4', 'Kafka', 'Apache Kafka',
                 'Nền tảng streaming sự kiện phân tán, message queue hiệu năng cao.'],
                ['5', 'Redis', '-',
                 'Cơ sở dữ liệu in-memory, dùng cho cache, session, rate limiting, blacklist.'],
                ['6', 'Elasticsearch', '-',
                 'Công cụ tìm kiếm và phân tích dữ liệu phân tán, hỗ trợ full-text search.'],
                ['7', 'Eureka', 'Netflix Eureka',
                 'Service registry – nơi các service đăng ký và tìm kiếm lẫn nhau.'],
                ['8', 'Prometheus', '-',
                 'Hệ thống thu thập và lưu trữ metrics theo thời gian thực.'],
                ['9', 'Grafana', '-',
                 'Công cụ trực quan hóa metrics và tạo dashboard.'],
                ['10', 'Resilience4J', '-',
                 'Thư viện Java hỗ trợ circuit breaker, retry, rate limiter, bulkhead.'],
                ['11', 'MapStruct', '-',
                 'Thư viện Java sinh code mapping tự động giữa DTO và Entity.'],
                ['12', 'Caffeine', '-',
                 'Thư viện cache in-memory cho Java, thay thế Guava Cache.'],
            ]
        )

        self.doc.add_page_break()

    # ========== CHAPTER 1: OVERVIEW ==========

    def add_chapter_1(self):
        self.h1('CHƯƠNG 1: TỔNG QUAN DỰ ÁN')

        self.h2('1.1. Giới thiệu')
        self.body('Tài liệu này trình bày đặc tả chi tiết cho dự án "Hệ thống Thương mại Điện tử Kiến trúc Microservices" (Microservices E-Commerce Platform). Dự án xây dựng một nền tảng thương mại điện tử hoàn chỉnh theo kiến trúc microservices, bao gồm 16 service nghiệp vụ độc lập, cho phép triển khai riêng lẻ, mở rộng linh hoạt và bảo trì thuận lợi.')
        self.body('Hệ thống được thiết kế theo các nguyên tắc sau:')
        self.bullets([
            'Kiến trúc Microservices: Mỗi chức năng kinh doanh được tách thành một service độc lập với cơ sở dữ liệu riêng.',
            'Hexagonal Architecture (Ports & Adapters): Tách biệt logic nghiệp vụ khỏi chi tiết kỹ thuật.',
            'Domain-Driven Design (DDD): Mô hình hóa nghiệp vụ bằng Aggregate, Value Object, Repository, Domain Event.',
            'CQRS (Command Query Responsibility Segregation): Phân tách luồng ghi và đọc dữ liệu với Command/Query Handler riêng biệt.',
            'API Gateway Pattern: Điểm vào duy nhất cho mọi request từ client, tập trung xử lý xác thực và định tuyến.',
            'Service Discovery: Tự động phát hiện và đăng ký các service qua Netflix Eureka.',
            'Database per Service: Mỗi service sở hữu cơ sở dữ liệu riêng, không chia sẻ schema.',
            'Cloud-Native: Sẵn sàng triển khai trên Docker, Kubernetes với hỗ trợ health check, metrics, distributed tracing.',
        ])

        self.h2('1.2. Mục tiêu dự án')
        self.body('Dự án hướng tới các mục tiêu chính sau:')
        self.numbers([
            'Xây dựng nền tảng thương mại điện tử hoàn chỉnh với đầy đủ nghiệp vụ cốt lõi: danh mục, sản phẩm, giỏ hàng, đơn hàng, thanh toán, vận chuyển, đánh giá.',
            'Áp dụng kiến trúc microservices để đảm bảo tính độc lập, khả năng mở rộng và chịu lỗi cao.',
            'Triển khai xác thực và phân quyền tập trung bằng JWT kết hợp Redis cache cho permissions (giảm kích thước token, tăng linh hoạt cập nhật quyền).',
            'Hỗ trợ giao tiếp giữa các service qua REST (đồng bộ với client) và gRPC (đồng bộ hiệu năng cao giữa services).',
            'Xây dựng API Gateway với circuit breaker, rate limiting, JWT validation và load balancing.',
            'Tích hợp Docker Compose và dự kiến Kubernetes cho triển khai tự động.',
            'Thiết lập hệ thống giám sát với Prometheus và Grafana cho quan sát toàn hệ thống.',
            'Áp dụng chiến lược kiểm thử bao gồm unit test, integration test với độ bao phủ hợp lý.',
            'Dự kiến tích hợp AI Recommendation, Kafka message queue, Elasticsearch full-text search để nâng cao trải nghiệm người dùng.',
        ])

        self.h2('1.3. Phạm vi dự án')
        self.body('Hệ thống hiện tại gồm 16 service được triển khai theo kiến trúc microservices. Dưới đây là danh sách đầy đủ các service:')
        self.table_caption(1, 'Danh sách các service trong dự án')
        self.styled_table(
            ['STT', 'Service', 'Chức năng', 'Trạng thái'],
            [
                ['1', 'API Gateway', 'Định tuyến, JWT filter, circuit breaker, rate limiting', 'Đã hoàn thành'],
                ['2', 'Eureka Server', 'Service discovery và registry', 'Đã hoàn thành'],
                ['3', 'Auth Service', 'Xác thực, phân quyền, quản lý token JWT, token blacklist, Redis permission cache', 'Đã hoàn thành'],
                ['4', 'Catalog Service', 'Quản lý danh mục, sản phẩm, biến thể (SKU), thuộc tính (đã gộp Category + Product)', 'Đã hoàn thành'],
                ['5', 'Cart Service', 'Quản lý giỏ hàng người dùng', 'Đã hoàn thành'],
                ['6', 'Order Service', 'Tạo và quản lý đơn hàng, trạng thái đơn hàng', 'Đã hoàn thành'],
                ['7', 'Inventory Service', 'Quản lý tồn kho sản phẩm, cập nhật số lượng', 'Đã hoàn thành'],
                ['8', 'Payment Service', 'Xử lý thanh toán, tích hợp cổng thanh toán', 'Đã hoàn thành'],
                ['9', 'Shipping Service', 'Quản lý vận chuyển, theo dõi đơn hàng', 'Đã hoàn thành'],
                ['10', 'User Profile Service', 'Quản lý hồ sơ, địa chỉ, thông tin bổ sung của user', 'Đã hoàn thành'],
                ['11', 'Notification Service', 'Gửi thông báo email, push notification', 'Đã hoàn thành'],
                ['12', 'Review Service', 'Đánh giá và nhận xét sản phẩm', 'Đã hoàn thành'],
                ['13', 'Voucher Service', 'Quản lý phiếu giảm giá', 'Đã hoàn thành'],
                ['14', 'Wishlist Service', 'Danh sách yêu thích', 'Đã hoàn thành'],
                ['15', 'Flash Sale Service', 'Chương trình khuyến mãi giảm giá theo thời gian', 'Đã hoàn thành'],
                ['16', 'Search Service', 'Tìm kiếm sản phẩm nâng cao (dự kiến tích hợp Elasticsearch)', 'Đã hoàn thành'],
                ['17', 'Analytics Service', 'Thu thập và phân tích dữ liệu người dùng, đơn hàng', 'Đã hoàn thành'],
                ['18', 'Recommendation Service', 'Gợi ý sản phẩm dựa trên hành vi người dùng', 'Đã hoàn thành'],
                ['19', 'Common Library', 'Thư viện dùng chung: exception handler, security filter, JWT validator, DTO, logging, performance monitoring, Redis permission cache', 'Đã hoàn thành'],
            ]
        )

        self.h2('1.4. Đối tượng sử dụng')
        self.table_caption(1, 'Các đối tượng sử dụng hệ thống')
        self.styled_table(
            ['STT', 'Đối tượng', 'Mô tả', 'Quyền hạn'],
            [
                ['1', 'Admin', 'Quản trị viên hệ thống',
                 'Toàn quyền: quản lý user, sản phẩm, danh mục, đơn hàng, báo cáo, voucher, flash sale'],
                ['2', 'Manager', 'Quản lý nghiệp vụ',
                 'Quản lý sản phẩm, đơn hàng, tồn kho, không có quyền quản trị user'],
                ['3', 'User (Khách hàng)', 'Người dùng đã đăng ký',
                 'Xem sản phẩm, giỏ hàng, đặt hàng, xem lịch sử, đánh giá, wishlist'],
                ['4', 'Guest (Khách)', 'Người dùng chưa đăng ký',
                 'Xem sản phẩm, tìm kiếm, đăng ký tài khoản'],
                ['5', 'Service (Hệ thống)', 'Các microservice nội bộ',
                 'Giao tiếp nội bộ qua gRPC và REST, đọc role-permissions cache'],
            ]
        )

        self.h2('1.5. Cấu trúc tài liệu')
        self.body('Tài liệu được tổ chức thành 13 chương và phần phụ lục như sau:')
        self.table_caption(1, 'Cấu trúc nội dung tài liệu')
        self.styled_table(
            ['Chương', 'Tên chương', 'Nội dung chính'],
            [
                ['1', 'Tổng quan dự án', 'Giới thiệu, mục tiêu, phạm vi, đối tượng sử dụng'],
                ['2', 'Kiến trúc hệ thống', 'Kiến trúc tổng thể, Hexagonal, DDD, CQRS, topology, công nghệ'],
                ['3', 'Đặc tả yêu cầu', 'Yêu cầu chức năng (16 module) và phi chức năng'],
                ['4', 'Use Case', 'Danh sách actor, tổng hợp use case, đặc tả chi tiết'],
                ['5', 'Thiết kế CSDL', 'ERD, các bảng dữ liệu chi tiết, quan hệ, chỉ mục'],
                ['6', 'Thiết kế API', 'RESTful API endpoints, request/response format'],
                ['7', 'Luồng xử lý', 'Sequence diagram các luồng chính'],
                ['8', 'Giao tiếp giữa các service', 'gRPC, proto definitions, ma trận giao tiếp'],
                ['9', 'Bảo mật', 'JWT, RBAC + Redis cache, token revocation, gateway filter'],
                ['10', 'Kiểm thử', 'Unit test, integration test, chiến lược kiểm thử'],
                ['11', 'Giám sát và vận hành', 'Logging, Prometheus, Grafana, health check'],
                ['12', 'Triển khai', 'Docker Compose, K8s, CI/CD'],
                ['13', 'Lộ trình phát triển', 'Hiện trạng và công nghệ dự kiến bổ sung'],
            ]
        )

    # ========== CHAPTER 2: ARCHITECTURE ==========

    def add_chapter_2(self):
        self.h1('CHƯƠNG 2: KIẾN TRÚC HỆ THỐNG')

        self.h2('2.1. Kiến trúc tổng thể')
        self.body('Hệ thống sử dụng kiến trúc Microservices với API Gateway làm điểm vào duy nhất. Mỗi service hoạt động độc lập, có cơ sở dữ liệu riêng (Database per Service) và giao tiếp với nhau qua REST API hoặc gRPC tùy theo ngữ cảnh.')
        self.body('Các thành phần cốt lõi của hệ thống bao gồm:')
        self.bullets([
            'API Gateway (port 8080): Spring Cloud Gateway xử lý định tuyến, JWT validation, CORS, rate limiting, circuit breaker.',
            'Eureka Server (port 8761): Service registry lưu trữ thông tin các instance đang hoạt động.',
            'Auth Service (port 8081, gRPC 9091): Quản lý xác thực, token, RBAC và Redis permission cache warmup.',
            'Catalog Service (port 8083): Quản lý danh mục, sản phẩm, biến thể và thuộc tính.',
            '14 business services (port 8084-8097): Cart, Order, Inventory, Payment, Shipping, User Profile, Notification, Review, Voucher, Wishlist, Flash Sale, Search, Analytics, Recommendation.',
            'Infrastructure: PostgreSQL (DB per service), Redis (cache + blacklist + permission cache), Prometheus, Grafana.',
        ])
        self.body('Sơ đồ kiến trúc tổng thể:')
        self.code(
            '                 +------------------+\n'
            '                 |     Client       |  (Web / Mobile)\n'
            '                 +--------+---------+\n'
            '                          |\n'
            '                          v\n'
            '                 +------------------+\n'
            '                 |   API Gateway    |  :8080\n'
            '                 | (Spring Cloud GW)|  - JWT Filter\n'
            '                 |                  |  - Circuit Breaker\n'
            '                 |                  |  - Rate Limiting\n'
            '                 +--+--+--+--+--+--++\n'
            '                    |  |  |  |  |  |\n'
            '       +------------+  |  |  |  |  +------------+\n'
            '       v               v  v  v  v               v\n'
            '  +---------+    +----------+ ... +----------+  +---------+\n'
            '  | Auth    |    | Catalog  |     | Analytics|  | Eureka  |\n'
            '  | :8081   |    |  :8083   |     |  :8096   |  |  :8761  |\n'
            '  | gRPC    |    |          |     |          |  |         |\n'
            '  | :9091   |    |          |     |          |  |         |\n'
            '  +----+----+    +----+-----+     +----+-----+  +---------+\n'
            '       |              |                |\n'
            '       v              v                v\n'
            '  +---------+    +----------+     +----------+\n'
            '  | auth_db |    |catalog_db|     |analytics_|\n'
            '  | Postgres|    | Postgres |     |    db    |\n'
            '  +---------+    +----------+     +----------+\n'
            '\n'
            '  Shared Infrastructure:\n'
            '  +----------+  +-------------+  +------------+\n'
            '  |  Redis   |  | Prometheus  |  |  Grafana   |\n'
            '  |  :6379   |  |   :9090     |  |   :3000    |\n'
            '  | (cache + |  | (metrics)   |  |(dashboard) |\n'
            '  | blacklist|  |             |  |            |\n'
            '  +----------+  +-------------+  +------------+\n'
        )
        self.figure_caption(2, 'Sơ đồ kiến trúc tổng thể hệ thống Microservices')

        self.h2('2.2. Mô hình kiến trúc Hexagonal & DDD')
        self.body('Mỗi service được thiết kế theo kiến trúc Hexagonal (Ports & Adapters) kết hợp với Domain-Driven Design. Triết lý chính là tách biệt hoàn toàn domain logic (nghiệp vụ cốt lõi) khỏi infrastructure (framework, database, messaging), giúp code dễ test, dễ thay đổi công nghệ và phản ánh đúng mô hình nghiệp vụ.')
        self.body('Cấu trúc thư mục chuẩn của mỗi service:')
        self.code(
            'src/main/java/com/example/{service}/\n'
            '├── interfaces/                    ← Adapters (inbound)\n'
            '│   └── rest/                      ← REST Controllers\n'
            '│       ├── XxxController.java\n'
            '│       └── dto/ (request, response)\n'
            '├── application/                   ← Application Layer (Use Cases)\n'
            '│   ├── service/                   ← Facades\n'
            '│   ├── command/                   ← CQRS Commands + Handlers\n'
            '│   ├── query/                     ← CQRS Queries + Handlers\n'
            '│   ├── event/                     ← Event Handlers (@EventListener)\n'
            '│   ├── dto/                       ← Application DTOs\n'
            '│   └── common/                    ← Command/Query interfaces\n'
            '├── domain/                        ← Domain Layer (Business Logic)\n'
            '│   ├── model/                     ← Aggregates, Entities, Value Objects\n'
            '│   ├── repository/                ← Repository Interfaces (Ports)\n'
            '│   ├── service/                   ← Domain Services\n'
            '│   └── event/                     ← Domain Events\n'
            '└── infrastructure/                ← Adapters (outbound)\n'
            '    ├── persistence/               ← JPA Entities + Repository Impls\n'
            '    ├── security/                  ← JWT, BCrypt, token blacklist\n'
            '    ├── grpc/                      ← gRPC clients/servers\n'
            '    └── event/                     ← Event publisher\n'
        )
        self.figure_caption(2, 'Cấu trúc thư mục chuẩn theo Hexagonal Architecture + DDD')

        self.body('Nguyên tắc phụ thuộc (Dependency Rule): Các lớp bên ngoài có thể phụ thuộc vào các lớp bên trong, nhưng không ngược lại. Cụ thể:')
        self.bullets([
            'interfaces → application → domain (hướng vào trong)',
            'infrastructure → domain (hiện thực hóa các Repository interface)',
            'domain KHÔNG phụ thuộc vào bất kỳ lớp nào khác – chỉ chứa logic thuần Java, không dùng framework.',
        ])

        self.h2('2.3. Pattern CQRS')
        self.body('Hệ thống áp dụng pattern CQRS để phân tách rõ ràng luồng xử lý Command (ghi dữ liệu) và Query (đọc dữ liệu). Mỗi Command/Query có Handler riêng biệt, giúp code rõ ràng, dễ mở rộng và tối ưu hiệu năng cho từng luồng.')
        self.table_caption(2, 'Minh họa CQRS trong Auth Service')
        self.styled_table(
            ['Loại', 'Tên', 'Mô tả'],
            [
                ['Command', 'RegisterUserCommand', 'Đăng ký người dùng mới'],
                ['Command', 'LoginCommand', 'Đăng nhập và phát JWT token'],
                ['Command', 'RefreshTokenCommand', 'Làm mới access token (token rotation)'],
                ['Command', 'LogoutCommand', 'Đăng xuất, revoke refresh token, blacklist access token'],
                ['Command', 'RevokeAllUserTokensCommand', 'Thu hồi toàn bộ token của user bằng cách tăng tokenVersion'],
                ['Query', 'GetUserByIdQuery', 'Truy vấn thông tin user theo ID'],
                ['Query', 'GetUserByUsernameQuery', 'Truy vấn user theo username'],
                ['Query', 'ValidateTokenQuery', 'Kiểm tra tính hợp lệ cơ bản của JWT'],
                ['Query', 'ValidateTokenFullQuery', 'Kiểm tra 4 lớp: signature, expiry, blacklist, tokenVersion'],
                ['Query', 'CheckPermissionQuery', 'Kiểm tra quyền cụ thể của user'],
                ['Query', 'CheckRoleQuery', 'Kiểm tra vai trò của user'],
            ]
        )

        self.h2('2.4. Topology hệ thống (16 services)')
        self.table_caption(2, 'Danh sách service và cấu hình port')
        self.styled_table(
            ['STT', 'Service', 'HTTP', 'gRPC', 'DB', 'Mô tả'],
            [
                ['1', 'API Gateway', '8080', '-', '-', 'Định tuyến, JWT filter, circuit breaker'],
                ['2', 'Eureka Server', '8761', '-', '-', 'Service discovery'],
                ['3', 'Auth Service', '8081', '9091', '5432', 'Xác thực, phân quyền, RBAC, token blacklist'],
                ['4', 'Catalog Service', '8083', '9082', '5434', 'Danh mục, sản phẩm, biến thể, thuộc tính'],
                ['5', 'Inventory Service', '8084', '-', '5436', 'Quản lý tồn kho'],
                ['6', 'Cart Service', '8085', '-', '5437', 'Giỏ hàng'],
                ['7', 'Order Service', '8086', '-', '5438', 'Đơn hàng'],
                ['8', 'User Profile Service', '8087', '-', '5439', 'Hồ sơ, địa chỉ'],
                ['9', 'Payment Service', '8088', '-', '5440', 'Thanh toán'],
                ['10', 'Notification Service', '8089', '-', '5441', 'Thông báo'],
                ['11', 'Review Service', '8090', '-', '5442', 'Đánh giá sản phẩm'],
                ['12', 'Voucher Service', '8091', '-', '5443', 'Phiếu giảm giá'],
                ['13', 'Shipping Service', '8092', '-', '5444', 'Vận chuyển'],
                ['14', 'Search Service', '8093', '-', '-', 'Tìm kiếm (Elasticsearch)'],
                ['15', 'Wishlist Service', '8094', '-', '5445', 'Danh sách yêu thích'],
                ['16', 'Flash Sale Service', '8095', '-', '5446', 'Khuyến mãi flash sale'],
                ['17', 'Analytics Service', '8096', '-', '5447', 'Phân tích dữ liệu'],
                ['18', 'Recommendation Service', '8097', '-', '5448', 'Gợi ý sản phẩm'],
                ['19', 'Redis', '6379', '-', '-', 'Cache, blacklist, permission cache'],
                ['20', 'PostgreSQL', '5432+', '-', '-', 'CSDL chính'],
                ['21', 'PgAdmin', '5050', '-', '-', 'UI quản lý CSDL'],
                ['22', 'Prometheus', '9090', '-', '-', 'Metrics collection'],
                ['23', 'Grafana', '3000', '-', '-', 'Dashboard visualization'],
            ]
        )

        self.h2('2.5. Công nghệ sử dụng')
        self.table_caption(2, 'Công nghệ cốt lõi trong dự án')
        self.styled_table(
            ['Nhóm', 'Công nghệ', 'Phiên bản', 'Mục đích'],
            [
                ['Backend Framework', 'Spring Boot', '3.5.8', 'Framework chính'],
                ['Cloud', 'Spring Cloud', '2024.0.0', 'Microservices infrastructure'],
                ['Ngôn ngữ', 'Java', '21 (LTS)', 'Ngôn ngữ lập trình chính'],
                ['Build Tool', 'Maven', '3.x', 'Quản lý dependency, build'],
                ['ORM', 'Spring Data JPA', '-', 'Truy xuất dữ liệu'],
                ['Bảo mật', 'Spring Security', '-', 'Xác thực, phân quyền'],
                ['JWT', 'JJWT', '0.12.6', 'Tạo và xác thực JWT token'],
                ['API Gateway', 'Spring Cloud Gateway', '-', 'Định tuyến, filter'],
                ['Circuit Breaker', 'Resilience4J', '-', 'Fault tolerance, fallback'],
                ['Service Discovery', 'Netflix Eureka', '-', 'Đăng ký và phát hiện service'],
                ['gRPC', 'gRPC-Java', '1.74.0', 'Giao tiếp nội bộ hiệu năng cao'],
                ['Protobuf', 'Protocol Buffers', '4.31.1', 'Định nghĩa gRPC message'],
                ['API Docs', 'SpringDoc OpenAPI', '2.6.0', 'Swagger UI documentation'],
                ['Mapping', 'MapStruct', '1.6.3', 'DTO mapping tự động'],
                ['Utility', 'Lombok', '1.18.38', 'Giảm boilerplate code'],
                ['Logging', 'Logback + Logstash', '8.0', 'Structured logging (JSON)'],
                ['Metrics', 'Micrometer', '1.14.2', 'Thu thập metrics, Prometheus'],
                ['Database', 'PostgreSQL', '15', 'CSDL chính (production)'],
                ['Database (Dev)', 'H2', '-', 'In-memory (development)'],
                ['Cache', 'Redis', '7', 'Cache, blacklist, permission cache'],
                ['Local Cache', 'Caffeine', '3.x', 'In-process cache, fallback khi Redis down'],
                ['Container', 'Docker + Compose', '-', 'Đóng gói và triển khai'],
                ['Monitoring', 'Prometheus + Grafana', '-', 'Giám sát metrics'],
                ['Testing', 'JUnit 5 + Mockito + AssertJ', '-', 'Unit và integration test'],
            ]
        )

    # ========== CHAPTER 3: REQUIREMENTS ==========

    def add_chapter_3(self):
        self.h1('CHƯƠNG 3: ĐẶC TẢ YÊU CẦU')

        self.h2('3.1. Yêu cầu chức năng theo module')
        self.body('Phần này mô tả yêu cầu chức năng của 16 service nghiệp vụ trong hệ thống.')

        self.h3('3.1.1. Auth Service')
        self.table_caption(3, 'Yêu cầu chức năng – Auth Service')
        self.styled_table(
            ['Mã', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-01', 'Đăng ký tài khoản',
                 'Người dùng đăng ký với username, email, password, họ tên. Kiểm tra trùng lặp, mã hóa password bằng BCrypt.', 'Cao'],
                ['FR-02', 'Đăng nhập',
                 'Đăng nhập bằng username/password, trả về access token (JWT 15 phút) và refresh token (7 ngày).', 'Cao'],
                ['FR-03', 'Làm mới token',
                 'Client gửi refresh token để nhận cặp token mới (token rotation). Phát hiện reuse attack và revoke cả token family.', 'Cao'],
                ['FR-04', 'Xác thực token',
                 'Kiểm tra 4 lớp: signature, expiry, blacklist (Redis), tokenVersion khớp với user.', 'Cao'],
                ['FR-05', 'Đăng xuất',
                 'Revoke refresh token và blacklist access token vào Redis với TTL bằng remaining lifetime.', 'Cao'],
                ['FR-06', 'Thu hồi toàn bộ token',
                 'Tăng tokenVersion của user – mọi JWT cũ bị vô hiệu ngay lập tức (nuclear option).', 'Cao'],
                ['FR-07', 'Xem thông tin user',
                 'Truy vấn thông tin chi tiết theo userId hoặc username (ADMIN/MANAGER).', 'Trung bình'],
                ['FR-08', 'Kiểm tra quyền',
                 'Kiểm tra user có permission cụ thể (đọc từ role mapping).', 'Cao'],
                ['FR-09', 'Kiểm tra vai trò',
                 'Kiểm tra user có role cụ thể.', 'Cao'],
                ['FR-10', 'Redis permission cache',
                 'Warmup Redis cache role→permissions khi khởi động và refresh khi admin thay đổi quyền.', 'Cao'],
                ['FR-11', 'Khởi tạo dữ liệu',
                 'Tự động tạo admin mặc định + các role/permission ban đầu khi khởi động lần đầu.', 'Cao'],
            ]
        )

        self.h3('3.1.2. Catalog Service')
        self.table_caption(3, 'Yêu cầu chức năng – Catalog Service')
        self.styled_table(
            ['Mã', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-12', 'Quản lý danh mục', 'CRUD danh mục phân cấp (parent-child), kích hoạt/vô hiệu hóa.', 'Cao'],
                ['FR-13', 'Quản lý sản phẩm (SPU)', 'CRUD sản phẩm với slug, thương hiệu, hình ảnh, danh mục.', 'Cao'],
                ['FR-14', 'Quản lý biến thể (SKU)', 'CRUD biến thể với giá, tồn kho, cân nặng, hình ảnh.', 'Cao'],
                ['FR-15', 'Quản lý thuộc tính', 'Tạo thuộc tính (màu, size…) và giá trị, gán cho biến thể.', 'Cao'],
                ['FR-16', 'Tìm kiếm sản phẩm', 'Tìm kiếm theo từ khóa, slug, danh mục.', 'Cao'],
                ['FR-17', 'Lấy nhiều sản phẩm', 'Batch API – lấy danh sách sản phẩm theo danh sách ID.', 'Trung bình'],
            ]
        )

        self.h3('3.1.3. Cart, Order, Inventory')
        self.body('Các service này xử lý luồng mua hàng cốt lõi. Cart quản lý giỏ hàng, Order tạo và theo dõi đơn hàng, Inventory quản lý tồn kho với reserve/release.')
        self.styled_table(
            ['Mã', 'Service', 'Tên yêu cầu', 'Mô tả'],
            [
                ['FR-18', 'Cart', 'Thêm/sửa/xóa item', 'CRUD item trong giỏ hàng của user'],
                ['FR-19', 'Cart', 'Xem giỏ hàng', 'Lấy giỏ hàng hiện tại của user'],
                ['FR-20', 'Order', 'Tạo đơn hàng', 'Tạo đơn từ giỏ, áp voucher, tính tổng tiền'],
                ['FR-21', 'Order', 'Xem đơn hàng', 'Chi tiết + lịch sử trạng thái'],
                ['FR-22', 'Order', 'Cập nhật trạng thái', 'PENDING → PAID → SHIPPING → DELIVERED'],
                ['FR-23', 'Order', 'Hủy đơn', 'User hủy khi còn ở trạng thái cho phép'],
                ['FR-24', 'Inventory', 'Quản lý tồn kho', 'CRUD bản ghi tồn kho cho từng SKU'],
                ['FR-25', 'Inventory', 'Reserve/Release', 'Giữ hàng khi đặt, giải phóng khi hủy/timeout'],
                ['FR-26', 'Inventory', 'Trừ tồn kho', 'Khi đơn hàng được xác nhận thanh toán'],
                ['FR-27', 'Inventory', 'Cảnh báo hết hàng', 'Thông báo khi số lượng dưới ngưỡng'],
            ]
        )

        self.h3('3.1.4. Payment, Shipping, User Profile')
        self.styled_table(
            ['Mã', 'Service', 'Tên yêu cầu', 'Mô tả'],
            [
                ['FR-28', 'Payment', 'Tạo payment', 'Khởi tạo giao dịch thanh toán cho đơn hàng'],
                ['FR-29', 'Payment', 'Xử lý webhook', 'Nhận webhook từ cổng thanh toán, cập nhật trạng thái'],
                ['FR-30', 'Payment', 'Hoàn tiền', 'Refund theo yêu cầu (ADMIN)'],
                ['FR-31', 'Shipping', 'Tạo shipment', 'Tạo đơn vận chuyển khi đơn hàng paid'],
                ['FR-32', 'Shipping', 'Theo dõi đơn', 'Tracking thông tin vận chuyển'],
                ['FR-33', 'Shipping', 'Cập nhật trạng thái', 'PENDING → PICKED_UP → IN_TRANSIT → DELIVERED'],
                ['FR-34', 'User Profile', 'Quản lý hồ sơ', 'Cập nhật thông tin cá nhân, avatar'],
                ['FR-35', 'User Profile', 'Quản lý địa chỉ', 'CRUD địa chỉ giao hàng'],
            ]
        )

        self.h3('3.1.5. Notification, Review, Voucher, Wishlist')
        self.styled_table(
            ['Mã', 'Service', 'Tên yêu cầu', 'Mô tả'],
            [
                ['FR-36', 'Notification', 'Gửi email', 'Email giao dịch (đăng ký, đơn hàng)'],
                ['FR-37', 'Notification', 'Push notification', 'Thông báo tới mobile app'],
                ['FR-38', 'Review', 'Tạo đánh giá', 'Rating + comment cho sản phẩm'],
                ['FR-39', 'Review', 'Duyệt đánh giá', 'ADMIN approve/reject'],
                ['FR-40', 'Voucher', 'Tạo voucher', 'ADMIN tạo với điều kiện, giá trị giảm'],
                ['FR-41', 'Voucher', 'Áp dụng voucher', 'Validate khi đặt hàng'],
                ['FR-42', 'Wishlist', 'Thêm/xóa wishlist', 'Đánh dấu sản phẩm yêu thích'],
                ['FR-43', 'Wishlist', 'Xem wishlist', 'Danh sách sản phẩm yêu thích của user'],
            ]
        )

        self.h3('3.1.6. Flash Sale, Search, Analytics, Recommendation')
        self.styled_table(
            ['Mã', 'Service', 'Tên yêu cầu', 'Mô tả'],
            [
                ['FR-44', 'Flash Sale', 'Tạo campaign', 'ADMIN tạo flash sale với thời gian và giá giảm'],
                ['FR-45', 'Flash Sale', 'Tham gia', 'User mua trong thời gian cho phép'],
                ['FR-46', 'Flash Sale', 'Chống oversell', 'Giới hạn số lượng qua Redis lock'],
                ['FR-47', 'Search', 'Tìm kiếm full-text', 'Tìm theo từ khóa'],
                ['FR-48', 'Search', 'Autocomplete', 'Gợi ý khi gõ'],
                ['FR-49', 'Search', 'Faceted search', 'Lọc theo category, giá, thương hiệu'],
                ['FR-50', 'Analytics', 'Thu thập event', 'User behavior, đơn hàng, tìm kiếm'],
                ['FR-51', 'Analytics', 'Báo cáo tổng quan', 'Doanh thu, đơn hàng, bán chạy'],
                ['FR-52', 'Recommendation', 'Gợi ý theo user', 'Collaborative filtering'],
                ['FR-53', 'Recommendation', 'Gợi ý tương tự', 'Content-based filtering'],
                ['FR-54', 'Recommendation', 'Trending', 'Sản phẩm bán chạy real-time'],
            ]
        )

        self.h2('3.2. Yêu cầu phi chức năng')
        self.table_caption(3, 'Yêu cầu phi chức năng')
        self.styled_table(
            ['Mã', 'Nhóm', 'Yêu cầu', 'Chi tiết'],
            [
                ['NFR-01', 'Hiệu năng', 'API response < 500ms (p95)',
                 'Áp dụng cho 95% request trong điều kiện tải bình thường'],
                ['NFR-02', 'Khả năng mở rộng', 'Horizontal scaling',
                 'Mỗi service scale độc lập qua container orchestration'],
                ['NFR-03', 'Bảo mật', 'Xác thực JWT + RBAC + Redis cache',
                 'BCrypt, JWT HS256, token blacklist, 4-layer validation, HTTPS prod'],
                ['NFR-04', 'Sẵn sàng cao', 'Uptime ≥ 99.5%',
                 'Circuit breaker, retry, health check, graceful degradation'],
                ['NFR-05', 'Khả năng bảo trì', 'Modular, clean code',
                 'Hexagonal + DDD + CQRS, code review, unit test'],
                ['NFR-06', 'Giám sát', 'Logging + metrics + tracing',
                 'Structured JSON logging, Prometheus metrics, Grafana dashboard'],
                ['NFR-07', 'Tương thích', 'RESTful API chuẩn',
                 'OpenAPI 3.0, versioning, CORS support'],
                ['NFR-08', 'Chịu lỗi', 'Resilient',
                 'Circuit breaker, timeout, retry, fallback cho external call'],
                ['NFR-09', 'Kiểm thử', 'Coverage > 60%',
                 'Unit test domain + application layer; integration test security'],
            ]
        )

    # ========== CHAPTER 4: USE CASE ==========

    def add_chapter_4(self):
        self.h1('CHƯƠNG 4: USE CASE')

        self.h2('4.1. Danh sách Actor')
        self.table_caption(4, 'Danh sách Actor trong hệ thống')
        self.styled_table(
            ['STT', 'Actor', 'Mô tả', 'Tương tác chính'],
            [
                ['1', 'Guest', 'Người dùng chưa đăng nhập',
                 'Xem sản phẩm, tìm kiếm, đăng ký tài khoản'],
                ['2', 'User', 'Khách hàng đã đăng nhập',
                 'Mua hàng, quản lý giỏ hàng, đánh giá, wishlist, xem lịch sử'],
                ['3', 'Manager', 'Quản lý nghiệp vụ',
                 'Quản lý sản phẩm, đơn hàng, tồn kho, xem báo cáo'],
                ['4', 'Admin', 'Quản trị viên hệ thống',
                 'Toàn quyền: user, role, voucher, flash sale, cấu hình'],
                ['5', 'System', 'Các microservice nội bộ',
                 'Giao tiếp gRPC, xác thực token, đọc permission cache'],
            ]
        )

        self.h2('4.2. Tổng hợp Use Case')
        self.table_caption(4, 'Tổng hợp Use Case toàn hệ thống')
        self.styled_table(
            ['Mã UC', 'Tên Use Case', 'Actor', 'Module'],
            [
                ['UC-01', 'Đăng ký tài khoản', 'Guest', 'Auth'],
                ['UC-02', 'Đăng nhập', 'Guest → User/Admin', 'Auth'],
                ['UC-03', 'Làm mới token', 'User, Admin', 'Auth'],
                ['UC-04', 'Đăng xuất', 'User, Admin', 'Auth'],
                ['UC-05', 'Thu hồi toàn bộ token', 'Admin, User (self)', 'Auth'],
                ['UC-06', 'Kiểm tra quyền/vai trò', 'System', 'Auth'],
                ['UC-07', 'Quản lý danh mục', 'Admin, Manager', 'Catalog'],
                ['UC-08', 'Quản lý sản phẩm', 'Admin, Manager', 'Catalog'],
                ['UC-09', 'Quản lý biến thể', 'Admin, Manager', 'Catalog'],
                ['UC-10', 'Tìm kiếm sản phẩm', 'Guest, User, Admin', 'Catalog / Search'],
                ['UC-11', 'Quản lý giỏ hàng', 'User', 'Cart'],
                ['UC-12', 'Đặt hàng', 'User', 'Order'],
                ['UC-13', 'Thanh toán', 'User', 'Payment'],
                ['UC-14', 'Theo dõi vận chuyển', 'User, Admin', 'Shipping'],
                ['UC-15', 'Quản lý tồn kho', 'Admin, Manager, System', 'Inventory'],
                ['UC-16', 'Đánh giá sản phẩm', 'User', 'Review'],
                ['UC-17', 'Duyệt đánh giá', 'Admin', 'Review'],
                ['UC-18', 'Sử dụng voucher', 'User', 'Voucher'],
                ['UC-19', 'Tạo/quản lý voucher', 'Admin', 'Voucher'],
                ['UC-20', 'Thêm vào wishlist', 'User', 'Wishlist'],
                ['UC-21', 'Tham gia flash sale', 'User', 'Flash Sale'],
                ['UC-22', 'Tạo flash sale campaign', 'Admin', 'Flash Sale'],
                ['UC-23', 'Quản lý hồ sơ/địa chỉ', 'User', 'User Profile'],
                ['UC-24', 'Nhận thông báo', 'User', 'Notification'],
                ['UC-25', 'Xem gợi ý sản phẩm', 'User, Guest', 'Recommendation'],
                ['UC-26', 'Xem báo cáo analytics', 'Admin', 'Analytics'],
            ]
        )

        self.h2('4.3. Chi tiết Use Case tiêu biểu')

        self.body('UC-02: Đăng nhập', bold=True)
        self.table_caption(4, 'Đặc tả Use Case UC-02')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-02'],
                ['Tên', 'Đăng nhập'],
                ['Actor', 'Guest → User/Admin'],
                ['Tiền điều kiện', 'Actor đã có tài khoản trong hệ thống.'],
                ['Luồng chính',
                 '1. Actor gửi POST /api/auth/login với username và password. '
                 '2. Auth Service tìm user theo username. '
                 '3. Validate trạng thái tài khoản (enabled, nonLocked…). '
                 '4. So sánh password với BCrypt hash. '
                 '5. Ghi nhận recordLogin() → phát UserLoggedInEvent. '
                 '6. Tạo refresh token (7 ngày) lưu DB. '
                 '7. Generate JWT access token (15 phút) chứa userId, roles, jti, tokenVersion. '
                 '8. Trả AuthResponseDTO gồm accessToken, refreshToken, user info.'],
                ['Luồng thay thế',
                 'A1: Username không tồn tại → lỗi 401. '
                 'A2: Password sai → lỗi 401. '
                 'A3: Tài khoản bị khóa/disabled → lỗi 403.'],
                ['Hậu điều kiện', 'Actor nhận được token; refresh token được lưu DB.'],
                ['Ghi chú', 'JWT access token không còn chứa permissions – được resolve qua Redis cache ở mỗi service.'],
            ]
        )

        self.body('UC-05: Thu hồi toàn bộ token của user', bold=True)
        self.table_caption(4, 'Đặc tả Use Case UC-05')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-05'],
                ['Tên', 'Revoke all user tokens'],
                ['Actor', 'Admin hoặc User (tự revoke)'],
                ['Tiền điều kiện', 'Actor đã đăng nhập với quyền hợp lệ.'],
                ['Luồng chính',
                 '1. Actor gửi POST /api/auth/revoke-all với userId. '
                 '2. Gateway validate JWT + forward. '
                 '3. Auth Service kiểm tra quyền (ADMIN hoặc chính user). '
                 '4. Tăng tokenVersion của user lên +1 trong DB. '
                 '5. Phát event TokensRevokedEvent. '
                 '6. Trả về 200 OK.'],
                ['Luồng thay thế',
                 'A1: Không có quyền → 403. A2: User không tồn tại → 404.'],
                ['Hậu điều kiện',
                 'Mọi JWT có tokenVersion cũ sẽ bị reject ở lớp validation thứ 4.'],
                ['Ghi chú',
                 'Nuclear option – dùng khi nghi ngờ tài khoản bị compromise.'],
            ]
        )

        self.body('UC-12: Đặt hàng', bold=True)
        self.table_caption(4, 'Đặc tả Use Case UC-12')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-12'],
                ['Tên', 'Đặt hàng từ giỏ hàng'],
                ['Actor', 'User'],
                ['Tiền điều kiện', 'User đã đăng nhập, có sản phẩm trong giỏ hàng.'],
                ['Luồng chính',
                 '1. User gửi POST /api/orders với cart items, địa chỉ, voucher. '
                 '2. Gateway validate JWT + forward tới Order Service. '
                 '3. Order Service gọi Inventory Service reserve tồn kho. '
                 '4. Gọi Voucher Service validate voucher (nếu có). '
                 '5. Tính tổng tiền, tạo Order với status PENDING. '
                 '6. Phát OrderCreatedEvent → Cart xóa giỏ hàng. '
                 '7. Phát OrderCreatedEvent → Payment khởi tạo giao dịch. '
                 '8. Trả về Order DTO.'],
                ['Luồng thay thế',
                 'A1: Hết hàng → 409. A2: Voucher không hợp lệ → 400. A3: Payment init fail → rollback order.'],
                ['Hậu điều kiện', 'Order được tạo, tồn kho bị giữ, payment chờ xử lý.'],
                ['Ghi chú', 'Cần áp dụng Saga pattern để đảm bảo consistency.'],
            ]
        )

    # ========== CHAPTER 5: DATABASE ==========

    def add_chapter_5(self):
        self.h1('CHƯƠNG 5: THIẾT KẾ CƠ SỞ DỮ LIỆU')

        self.h2('5.1. Tổng quan CSDL')
        self.body('Hệ thống áp dụng nguyên tắc "Database per Service" – mỗi microservice có cơ sở dữ liệu riêng, đảm bảo tính độc lập và loose coupling. Không có foreign key cross-service; mọi tham chiếu giữa services đều là logical (không enforce bởi DB).')
        self.table_caption(5, 'Danh sách cơ sở dữ liệu')
        self.styled_table(
            ['STT', 'Database', 'Service', 'Loại'],
            [
                ['1', 'auth_db', 'Auth Service', 'PostgreSQL 15'],
                ['2', 'catalog_db', 'Catalog Service', 'PostgreSQL 15'],
                ['3', 'inventory_db', 'Inventory Service', 'PostgreSQL 15'],
                ['4', 'cart_db', 'Cart Service', 'PostgreSQL 15'],
                ['5', 'order_db', 'Order Service', 'PostgreSQL 15'],
                ['6', 'profile_db', 'User Profile', 'PostgreSQL 15'],
                ['7', 'payment_db', 'Payment Service', 'PostgreSQL 15'],
                ['8', 'notification_db', 'Notification Service', 'PostgreSQL 15'],
                ['9', 'review_db', 'Review Service', 'PostgreSQL 15'],
                ['10', 'voucher_db', 'Voucher Service', 'PostgreSQL 15'],
                ['11', 'shipping_db', 'Shipping Service', 'PostgreSQL 15'],
                ['12', 'wishlist_db', 'Wishlist Service', 'PostgreSQL 15'],
                ['13', 'flashsale_db', 'Flash Sale Service', 'PostgreSQL 15'],
                ['14', 'analytics_db', 'Analytics Service', 'PostgreSQL 15'],
                ['15', 'recommendation_db', 'Recommendation', 'PostgreSQL 15'],
            ]
        )
        self.body('Ghi chú: Trong môi trường dev, hệ thống dùng H2 in-memory cho khởi động nhanh. Production chuyển sang PostgreSQL 15 qua Docker.')

        self.h2('5.2. Auth Service Database')
        self.body('Gồm 7 bảng: users, roles, permissions, user_roles, role_permissions, refresh_tokens, token_revocations.')

        self.body('Bảng users', bold=True)
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'username', 'VARCHAR(50)', 'UNIQUE, NOT NULL', 'Tên đăng nhập'],
                ['3', 'email', 'VARCHAR(100)', 'UNIQUE, NOT NULL', 'Địa chỉ email'],
                ['4', 'password', 'VARCHAR(255)', 'NOT NULL', 'BCrypt hash'],
                ['5', 'first_name', 'VARCHAR(50)', 'NULL', 'Tên'],
                ['6', 'last_name', 'VARCHAR(50)', 'NULL', 'Họ'],
                ['7', 'enabled', 'BOOLEAN', 'DEFAULT true', 'Trạng thái kích hoạt'],
                ['8', 'account_non_expired', 'BOOLEAN', 'DEFAULT true', 'Chưa hết hạn'],
                ['9', 'account_non_locked', 'BOOLEAN', 'DEFAULT true', 'Chưa bị khóa'],
                ['10', 'credentials_non_expired', 'BOOLEAN', 'DEFAULT true', 'Mật khẩu chưa hết hạn'],
                ['11', 'token_version', 'INT', 'DEFAULT 0', 'Phiên bản token (revoke all)'],
                ['12', 'last_login', 'TIMESTAMP', 'NULL', 'Lần đăng nhập gần nhất'],
                ['13', 'created_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian tạo'],
                ['14', 'updated_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian cập nhật'],
            ]
        )

        self.body('Bảng refresh_tokens (cập nhật với rotation + family)', bold=True)
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT PK', 'Khóa chính'],
                ['2', 'token_value', 'VARCHAR(255) UNIQUE', 'Giá trị token (UUID)'],
                ['3', 'user_id', 'BIGINT FK', 'User sở hữu'],
                ['4', 'family', 'VARCHAR(64)', 'ID family (phát hiện reuse)'],
                ['5', 'generation', 'INT', 'Thứ tự rotation trong family'],
                ['6', 'expiry', 'TIMESTAMP', 'Thời gian hết hạn'],
                ['7', 'revoked', 'BOOLEAN', 'Đã thu hồi chưa'],
                ['8', 'revoked_at', 'TIMESTAMP', 'Thời điểm thu hồi'],
                ['9', 'revoked_reason', 'VARCHAR(32)', 'NORMAL, REUSE, LOGOUT, ADMIN_REVOKE'],
                ['10', 'replaced_by_id', 'BIGINT', 'Token kế thừa sau rotation'],
                ['11', 'created_at', 'TIMESTAMP', 'Thời gian tạo'],
            ]
        )

        self.body('Bảng token_revocations (blacklist access token)', bold=True)
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT PK', 'Khóa chính'],
                ['2', 'token_id', 'VARCHAR(64) UNIQUE', 'JWT jti claim'],
                ['3', 'user_id', 'BIGINT', 'User sở hữu token'],
                ['4', 'revoked_at', 'TIMESTAMP', 'Thời điểm thu hồi'],
                ['5', 'expires_at', 'TIMESTAMP', 'Hết hạn tự nhiên'],
                ['6', 'reason', 'VARCHAR(32)', 'LOGOUT, ADMIN_REVOKE, SECURITY_BREACH'],
            ]
        )
        self.body('Các bảng còn lại: roles, permissions, user_roles, role_permissions giữ chuẩn RBAC.')

        self.h2('5.3. Catalog Service Database')
        self.body('Gộp cả danh mục, sản phẩm, biến thể, thuộc tính: categories, products, variants, attrs, attr_vals, variant_attrs.')

        self.body('Bảng products (SPU)', bold=True)
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT PK', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(200)', 'Tên sản phẩm'],
                ['3', 'slug', 'VARCHAR(200) UNIQUE', 'URL-friendly identifier'],
                ['4', 'description', 'TEXT', 'Mô tả chi tiết'],
                ['5', 'cat_id', 'BIGINT', 'FK → categories(id)'],
                ['6', 'brand', 'VARCHAR(100)', 'Thương hiệu'],
                ['7', 'thumb', 'VARCHAR(500)', 'URL ảnh đại diện'],
                ['8', 'images', 'TEXT', 'Danh sách ảnh (JSON)'],
                ['9', 'status', 'VARCHAR(20)', 'ACTIVE, INACTIVE, DRAFT'],
                ['10', 'version', 'BIGINT', 'Optimistic locking'],
                ['11', 'created_at', 'TIMESTAMP', 'Thời gian tạo'],
                ['12', 'updated_at', 'TIMESTAMP', 'Thời gian cập nhật'],
            ]
        )

        self.body('Bảng variants (SKU)', bold=True)
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT PK', 'Khóa chính'],
                ['2', 'product_id', 'BIGINT FK', 'Liên kết products(id)'],
                ['3', 'sku', 'VARCHAR(100) UNIQUE', 'Mã SKU'],
                ['4', 'price', 'DECIMAL(10,2)', 'Giá bán'],
                ['5', 'cost', 'DECIMAL(10,2)', 'Giá vốn'],
                ['6', 'sale_price', 'DECIMAL(10,2)', 'Giá khuyến mãi'],
                ['7', 'qty', 'INT', 'Tồn kho tạm (cache)'],
                ['8', 'weight', 'DECIMAL(10,3)', 'Cân nặng (kg)'],
                ['9', 'status', 'VARCHAR(20)', 'ACTIVE, INACTIVE'],
                ['10', 'created_at', 'TIMESTAMP', 'Thời gian tạo'],
            ]
        )

        self.h2('5.4. Business Services Database')
        self.body('Các business service khác có schema đơn giản hơn, mỗi service tập trung vào một bounded context:')
        self.table_caption(5, 'Tóm tắt schema các business service')
        self.styled_table(
            ['Service', 'Bảng chính', 'Mô tả'],
            [
                ['Cart', 'carts, cart_items', 'Giỏ hàng và các item'],
                ['Order', 'orders, order_items, order_status_history', 'Đơn hàng, item, lịch sử trạng thái'],
                ['Inventory', 'stocks, stock_movements, reservations', 'Tồn kho, biến động, giữ hàng'],
                ['Payment', 'payments, payment_transactions', 'Giao dịch thanh toán'],
                ['Shipping', 'shipments, tracking_events', 'Đơn vận chuyển và tracking'],
                ['User Profile', 'profiles, addresses', 'Hồ sơ và địa chỉ'],
                ['Notification', 'notifications, notification_templates', 'Thông báo và template'],
                ['Review', 'reviews, review_reports', 'Đánh giá và báo cáo vi phạm'],
                ['Voucher', 'vouchers, voucher_redemptions', 'Voucher và lịch sử sử dụng'],
                ['Wishlist', 'wishlists, wishlist_items', 'Danh sách yêu thích'],
                ['Flash Sale', 'flash_sales, flash_sale_items', 'Chiến dịch flash sale'],
                ['Analytics', 'events, reports', 'Event log và báo cáo'],
                ['Recommendation', 'user_preferences, similar_products', 'Dữ liệu gợi ý'],
            ]
        )

        self.h2('5.5. Chỉ mục (Indexes)')
        self.table_caption(5, 'Các chỉ mục quan trọng')
        self.styled_table(
            ['Service', 'Bảng', 'Chỉ mục', 'Cột', 'Mục đích'],
            [
                ['Auth', 'users', 'uk_username', 'username', 'Unique + lookup'],
                ['Auth', 'users', 'uk_email', 'email', 'Unique + lookup'],
                ['Auth', 'refresh_tokens', 'idx_rt_user', 'user_id', 'Lấy token theo user'],
                ['Auth', 'refresh_tokens', 'idx_rt_family', 'family', 'Reuse detection'],
                ['Auth', 'token_revocations', 'uk_token_id', 'token_id', 'Blacklist lookup'],
                ['Catalog', 'products', 'idx_prod_slug', 'slug', 'URL-based lookup'],
                ['Catalog', 'products', 'idx_prod_cat', 'cat_id', 'Filter theo danh mục'],
                ['Catalog', 'variants', 'uk_sku', 'sku', 'Unique SKU'],
                ['Order', 'orders', 'idx_orders_user', 'user_id', 'Đơn hàng của user'],
                ['Cart', 'carts', 'idx_cart_user', 'user_id', 'Giỏ hàng của user'],
                ['Review', 'reviews', 'idx_review_product', 'product_id', 'Đánh giá theo SP'],
            ]
        )

    # ========== CHAPTER 6: API ==========

    def add_chapter_6(self):
        self.h1('CHƯƠNG 6: THIẾT KẾ API')

        self.h2('6.1. Quy ước chung')
        self.bullets([
            'Base URL: http://localhost:8080 (qua API Gateway)',
            'Content-Type: application/json',
            'Authentication: Bearer Token (JWT) trong header Authorization',
            'Response format: ApiResponse<T> wrapper với trường success, message, data',
            'Error format: ErrorResponse với trường code, status, message, timestamp',
            'Pagination: query parameter page (0-based) và size (default 20)',
            'Versioning: hiện tại chưa versioning, dự kiến /api/v1/... trong tương lai',
        ])

        self.h2('6.2. Auth Service API')
        self.body('API công khai (không yêu cầu JWT):', bold=True)
        self.styled_table(
            ['Method', 'Endpoint', 'Mô tả'],
            [
                ['POST', '/api/auth/register', 'Đăng ký tài khoản mới'],
                ['POST', '/api/auth/login', 'Đăng nhập, nhận token'],
                ['POST', '/api/auth/refresh', 'Làm mới access token'],
                ['GET', '/api/auth/validate', 'Validate token cơ bản (legacy)'],
            ]
        )

        self.body('API bảo mật (yêu cầu JWT):', bold=True)
        self.styled_table(
            ['Method', 'Endpoint', 'Mô tả', 'Quyền'],
            [
                ['POST', '/api/auth/logout', 'Đăng xuất, revoke token', 'USER+'],
                ['POST', '/api/auth/validate-token', '4-layer validation cho inter-service', 'USER+'],
                ['POST', '/api/auth/revoke-all', 'Thu hồi toàn bộ token', 'ADMIN hoặc self'],
                ['GET', '/api/auth/user/{id}', 'Thông tin user theo ID', 'ADMIN/MANAGER hoặc self'],
                ['GET', '/api/auth/user?username=', 'Thông tin user theo username', 'ADMIN/MANAGER'],
                ['GET', '/api/auth/check-permission', 'Kiểm tra permission', 'ADMIN/MANAGER'],
                ['GET', '/api/auth/check-role', 'Kiểm tra role', 'ADMIN/MANAGER'],
                ['GET', '/api/auth/roles/{name}/permissions', 'Lấy permissions theo role', 'ADMIN'],
            ]
        )

        self.h2('6.3. Catalog Service API')
        self.styled_table(
            ['Method', 'Endpoint', 'Mô tả', 'Quyền'],
            [
                ['POST', '/api/categories', 'Tạo danh mục', 'ADMIN'],
                ['PUT', '/api/categories/{id}', 'Cập nhật danh mục', 'ADMIN'],
                ['GET', '/api/categories', 'Danh sách danh mục', 'Public'],
                ['GET', '/api/categories/{id}', 'Chi tiết danh mục', 'Public'],
                ['DELETE', '/api/categories/{id}', 'Xóa danh mục', 'ADMIN'],
                ['POST', '/api/products', 'Tạo sản phẩm', 'ADMIN/MANAGER'],
                ['PUT', '/api/products/{id}', 'Cập nhật sản phẩm', 'ADMIN/MANAGER'],
                ['GET', '/api/products', 'Danh sách sản phẩm', 'Public'],
                ['GET', '/api/products/{id}', 'Chi tiết sản phẩm', 'Public'],
                ['GET', '/api/products/slug/{slug}', 'Tìm theo slug', 'Public'],
                ['GET', '/api/products/search?q=', 'Tìm kiếm', 'Public'],
                ['POST', '/api/variants', 'Tạo biến thể', 'ADMIN/MANAGER'],
                ['PATCH', '/api/variants/{id}/stock', 'Cập nhật tồn kho', 'ADMIN/MANAGER'],
                ['POST', '/api/attrs', 'Tạo thuộc tính', 'ADMIN'],
                ['POST', '/api/attrs/{id}/values', 'Thêm giá trị thuộc tính', 'ADMIN'],
            ]
        )

        self.h2('6.4. Business Services API')
        self.body('Tổng hợp endpoint tiêu biểu của các business service:')
        self.styled_table(
            ['Service', 'Method', 'Endpoint', 'Mô tả'],
            [
                ['Cart', 'GET', '/api/cart', 'Xem giỏ hàng'],
                ['Cart', 'POST', '/api/cart/items', 'Thêm vào giỏ'],
                ['Cart', 'PUT', '/api/cart/items/{id}', 'Cập nhật số lượng'],
                ['Cart', 'DELETE', '/api/cart/items/{id}', 'Xóa item'],
                ['Order', 'POST', '/api/orders', 'Tạo đơn hàng'],
                ['Order', 'GET', '/api/orders/{id}', 'Chi tiết đơn hàng'],
                ['Order', 'GET', '/api/orders', 'Danh sách đơn hàng'],
                ['Inventory', 'GET', '/api/inventory/{variantId}', 'Xem tồn kho'],
                ['Inventory', 'POST', '/api/inventory/reserve', 'Giữ hàng'],
                ['Payment', 'POST', '/api/payments', 'Tạo thanh toán'],
                ['Payment', 'POST', '/api/payments/webhook', 'Webhook từ gateway'],
                ['Shipping', 'POST', '/api/shipments', 'Tạo shipment (ADMIN)'],
                ['Shipping', 'GET', '/api/shipments/{id}', 'Theo dõi shipment'],
                ['User Profile', 'GET', '/api/profiles/me', 'Hồ sơ của user'],
                ['User Profile', 'POST', '/api/profiles/addresses', 'Thêm địa chỉ'],
                ['Notification', 'GET', '/api/notifications', 'Danh sách thông báo'],
                ['Review', 'POST', '/api/reviews', 'Tạo đánh giá'],
                ['Review', 'POST', '/api/reviews/{id}/approve', 'Duyệt (ADMIN)'],
                ['Voucher', 'POST', '/api/vouchers', 'Tạo voucher (ADMIN)'],
                ['Voucher', 'POST', '/api/vouchers/redeem', 'Áp dụng voucher'],
                ['Wishlist', 'POST', '/api/wishlist', 'Thêm vào wishlist'],
                ['Flash Sale', 'GET', '/api/flash-sales', 'Flash sale đang diễn ra'],
                ['Flash Sale', 'POST', '/api/flash-sales', 'Tạo flash sale (ADMIN)'],
                ['Search', 'GET', '/api/search?q=', 'Tìm kiếm nâng cao'],
                ['Analytics', 'GET', '/api/analytics/events', 'Xem events (ADMIN)'],
                ['Recommendation', 'GET', '/api/recommendations/for-user', 'Gợi ý cho user'],
            ]
        )

    # ========== CHAPTER 7: FLOWS ==========

    def add_chapter_7(self):
        self.h1('CHƯƠNG 7: LUỒNG XỬ LÝ')

        self.h2('7.1. Luồng đăng ký tài khoản')
        self.code(
            'Client           API Gateway         Auth Service          Database\n'
            '  |                  |                     |                    |\n'
            '  |-- POST /register->|                    |                    |\n'
            '  |                  |-- Forward --------->|                    |\n'
            '  |                  |                     |-- Check username-->|\n'
            '  |                  |                     |<-- OK/Exists ------|\n'
            '  |                  |                     |-- Check email --->|\n'
            '  |                  |                     |<-- OK/Exists -----|\n'
            '  |                  |                     |-- BCrypt hash      |\n'
            '  |                  |                     |-- Save user ----->|\n'
            '  |                  |                     |-- Assign USER role |\n'
            '  |                  |                     |-- Generate JWT     |\n'
            '  |                  |                     |-- Save refresh -->|\n'
            '  |                  |<-- AuthResponse ----|                    |\n'
            '  |<-- 200 + tokens -|                     |                    |\n'
        )
        self.figure_caption(7, 'Luồng đăng ký tài khoản')

        self.h2('7.2. Luồng đăng nhập')
        self.code(
            'Client          API Gateway          Auth Service          Database\n'
            '  |                  |                     |                    |\n'
            '  |-- POST /login -->|                     |                    |\n'
            '  |                  |-- Forward --------->|                    |\n'
            '  |                  |                     |-- Find user ----->|\n'
            '  |                  |                     |<-- User data -----|\n'
            '  |                  |                     |-- Validate status  |\n'
            '  |                  |                     |-- Verify BCrypt    |\n'
            '  |                  |                     |-- Record login     |\n'
            '  |                  |                     |-- Gen refresh --->|\n'
            '  |                  |                     |-- Gen JWT (15m)    |\n'
            '  |                  |                     |   (sub, userId,    |\n'
            '  |                  |                     |    roles, jti,     |\n'
            '  |                  |                     |    tokenVersion)   |\n'
            '  |                  |<-- AuthResponse ----|                    |\n'
            '  |<-- 200 + tokens -|                     |                    |\n'
        )
        self.figure_caption(7, 'Luồng đăng nhập (JWT không chứa permissions)')

        self.h2('7.3. Luồng xử lý request qua Gateway')
        self.code(
            'Client         API Gateway       JWT Filter        Downstream Service\n'
            '  |                 |                |                     |\n'
            '  |--GET /api/xxx ->|                |                     |\n'
            '  | (Bearer token)  |-- Route check->|                     |\n'
            '  |                 |                |-- Extract token     |\n'
            '  |                 |                |-- Verify signature  |\n'
            '  |                 |                |-- Check expiry      |\n'
            '  |                 |                |-- Extract claims    |\n'
            '  |                 |<-- Add headers-|                     |\n'
            '  |                 |  X-User-Id     |                     |\n'
            '  |                 |  X-User-Name   |                     |\n'
            '  |                 |  X-Token-Id    |                     |\n'
            '  |                 |  X-Token-Ver   |                     |\n'
            '  |                 |-- Forward ------------------------- >|\n'
            '  |                 |                |                     |- local JWT verify\n'
            '  |                 |                |                     |- resolve roles from JWT\n'
            '  |                 |                |                     |- lookup permissions:\n'
            '  |                 |                |                     |    1) Caffeine local\n'
            '  |                 |                |                     |    2) Redis SMEMBERS\n'
            '  |                 |                |                     |    3) empty (degraded)\n'
            '  |                 |                |                     |- set SecurityContext\n'
            '  |                 |<-- Response ------------------------ |- process business logic\n'
            '  |<-- 200 + data --|                |                     |\n'
        )
        self.figure_caption(7, 'Luồng xử lý request qua Gateway + permission resolution')

        self.h2('7.4. Luồng phân giải permission qua Redis cache')
        self.body('Sau refactor, JWT không còn chứa permissions. Mỗi service tự resolve permissions từ roles trong JWT thông qua 2 lớp cache:')
        self.code(
            '                      +------------------+\n'
            '                      |  JWT roles claim |\n'
            '                      |  [ADMIN,MANAGER] |\n'
            '                      +--------+---------+\n'
            '                               |\n'
            '                               v\n'
            '              +---------------------------------+\n'
            '              | JwtAuthenticationFilter         |\n'
            '              |  .resolvePermissions(roles)     |\n'
            '              +----------------+----------------+\n'
            '                               |\n'
            '                               v\n'
            '              +---------------------------------+\n'
            '              | RolePermissionCacheService      |\n'
            '              +----------------+----------------+\n'
            '                               |\n'
            '           +-------------------+-------------------+\n'
            '           |                   |                   |\n'
            '           v                   v                   v\n'
            '   +---------------+   +---------------+   +---------------+\n'
            '   | 1. Caffeine   |   | 2. Redis SET  |   | 3. Empty list |\n'
            '   |    local      |-->|   SMEMBERS    |-->| (degraded:     |\n'
            '   |   TTL 2 min   |   |   TTL 5 min   |   |  roles-only)   |\n'
            '   +---------------+   +---------------+   +---------------+\n'
            '           |                   |\n'
            '           v                   v\n'
            '   Cache hit -> dùng    Cache miss -> ghi\n'
            '                        vào Caffeine + dùng\n'
            '\n'
            'Redis keys: role_permissions:{roleName} -> SET of permission names\n'
            'Warmup: Auth Service khởi động -> load tất cả role từ DB -> SADD vào Redis\n'
        )
        self.figure_caption(7, 'Luồng phân giải permission với 2-layer cache (Caffeine + Redis)')

        self.h2('7.5. Luồng thu hồi token (4-layer validation)')
        self.code(
            'Client             Service          Auth Service        Redis      Database\n'
            '  |                   |                  |                |            |\n'
            '  |-- Request + JWT ->|                  |                |            |\n'
            '  |                   |-- 1. Verify sig -|                |            |\n'
            '  |                   |-- 2. Check exp --|                |            |\n'
            '  |                   |-- 3. Check blacklist ----------->  |            |\n'
            '  |                   |                                    |            |\n'
            '  |                   |<-- EXISTS? -----------------------|            |\n'
            '  |                   |   (fallback DB if Redis down) ---------------->|\n'
            '  |                   |                                                 |\n'
            '  |                   |-- 4. Check tokenVersion match user ------------>|\n'
            '  |                   |    (gRPC or cached)                              |\n'
            '  |                   |<-- match? ---------------------------------------|\n'
            '  |                   |                                                 |\n'
            '  |  any layer fail   |                                                 |\n'
            '  |<-- 401 -----------|                                                 |\n'
            '  |                   |                                                 |\n'
            '  |<-- 200 process ---|                                                 |\n'
        )
        self.figure_caption(7, 'Luồng 4-layer token validation')

    # ========== CHAPTER 8: COMMUNICATION ==========

    def add_chapter_8(self):
        self.h1('CHƯƠNG 8: GIAO TIẾP GIỮA CÁC SERVICE')

        self.h2('8.1. Tổng quan')
        self.body('Hệ thống sử dụng 3 phương thức giao tiếp:')
        self.bullets([
            'REST API (đồng bộ): Giao tiếp từ client tới service qua API Gateway.',
            'gRPC (đồng bộ, hiệu năng cao): Giao tiếp trực tiếp giữa các service nội bộ qua HTTP/2 + Protobuf.',
            'Event-driven (bất đồng bộ): Spring ApplicationEventPublisher trong cùng service; dự kiến Kafka cho cross-service.',
        ])

        self.h2('8.2. Ma trận giao tiếp')
        self.table_caption(8, 'Ma trận giao tiếp giữa các service')
        self.styled_table(
            ['Từ', 'Đến', 'Giao thức', 'Mục đích'],
            [
                ['Client', 'API Gateway', 'REST/HTTP', 'Mọi request từ client'],
                ['API Gateway', 'Tất cả services', 'REST/HTTP', 'Định tuyến request'],
                ['Catalog Service', 'Auth Service', 'gRPC', 'Validate permission'],
                ['Order Service', 'Inventory Service', 'gRPC', 'Reserve/release stock'],
                ['Order Service', 'Voucher Service', 'gRPC', 'Validate voucher'],
                ['Order Service', 'Payment Service', 'REST/Event', 'Khởi tạo payment'],
                ['Order Service', 'Shipping Service', 'Event', 'Tạo shipment sau khi paid'],
                ['Order Service', 'Notification Service', 'Event', 'Thông báo order status'],
                ['Cart Service', 'Catalog Service', 'gRPC', 'Lấy thông tin sản phẩm'],
                ['All Services', 'Auth Service', 'gRPC', 'Validate token, get user info'],
                ['All Services', 'Redis', 'TCP', 'Đọc role permissions cache'],
                ['All Services', 'Eureka', 'REST', 'Service registration'],
            ]
        )

        self.h2('8.3. gRPC Service Definitions')
        self.body('Auth Service cung cấp gRPC server trên port 9091 với các method:')
        self.styled_table(
            ['Method', 'Request', 'Response', 'Mô tả'],
            [
                ['ValidateToken', 'token', 'valid, userId, username, roles', 'Validate JWT cơ bản'],
                ['ValidateTokenFull', 'token', 'valid, reason, userId, roles', '4-layer validation'],
                ['GetUserById', 'userId', 'user info', 'Lấy user theo ID'],
                ['GetUserByUsername', 'username', 'user info', 'Lấy user theo username'],
                ['CheckPermission', 'userId, permission', 'hasPermission', 'Kiểm tra quyền'],
                ['CheckRole', 'userId, role', 'hasRole', 'Kiểm tra vai trò'],
            ]
        )
        self.body('Catalog Service gRPC (port 9082): GetCategory, GetProduct, ValidateCategoryId, ListVariantsByProduct…')
        self.body('Các proto file được định nghĩa trong grpc-lib module và share giữa các service.')

    # ========== CHAPTER 9: SECURITY ==========

    def add_chapter_9(self):
        self.h1('CHƯƠNG 9: BẢO MẬT')

        self.h2('9.1. Tổng quan bảo mật nhiều lớp')
        self.body('Hệ thống áp dụng mô hình defense-in-depth với nhiều lớp bảo vệ độc lập:')
        self.bullets([
            'API Gateway: JWT validation lớp 1, CORS, rate limiting, circuit breaker.',
            'Service Filter: JWT validation lớp 2, thiết lập Spring SecurityContext, permission resolution.',
            'Method Security: @PreAuthorize trên controller kiểm tra role/permission.',
            'Domain Validation: Business rule validation trong domain layer.',
            'Database: Unique constraint, foreign key, BCrypt hash password.',
            'Redis: Token blacklist + permission cache.',
        ])

        self.h2('9.2. JWT (JSON Web Token)')
        self.table_caption(9, 'Cấu hình JWT thực tế')
        self.styled_table(
            ['Thuộc tính', 'Giá trị', 'Mô tả'],
            [
                ['Thuật toán', 'HS256 (HMAC-SHA-256)',
                 'Ký bằng secret key đối xứng >= 256 bit'],
                ['Access Token TTL', '900,000 ms (15 phút)',
                 'Ngắn để giảm cửa sổ tấn công khi token bị lộ'],
                ['Refresh Token TTL', '604,800,000 ms (7 ngày)',
                 'Dài để UX tốt, chống lộ bằng rotation + reuse detection'],
                ['Header format', 'Authorization: Bearer {token}',
                 'Chuẩn RFC 6750'],
                ['Storage', 'Access: client RAM; Refresh: DB + httpOnly cookie',
                 'Không lưu access token vào localStorage'],
            ]
        )

        self.body('Cấu trúc JWT payload (sau refactor – KHÔNG còn permissions):', bold=True)
        self.code(
            '{\n'
            '  "sub": "john_doe",           // Username\n'
            '  "userId": 1,                 // User ID\n'
            '  "email": "john@example.com", // Email\n'
            '  "roles": ["ADMIN"],          // Role list (permissions resolved từ Redis)\n'
            '  "jti": "uuid-v4",            // JWT ID – dùng cho blacklist\n'
            '  "tokenVersion": 0,           // Revoke-all version\n'
            '  "iat": 1707580800,           // Issued at\n'
            '  "exp": 1707581700            // Expiration (iat + 900s)\n'
            '}\n'
        )
        self.body('Lưu ý quan trọng: Trước đây JWT chứa cả trường "permissions" dạng list. Hiện tại đã bỏ để giảm kích thước token (với 1000+ permission, JWT có thể vượt 28KB vượt quá HTTP header limit). Permissions được resolve runtime qua Redis + Caffeine cache.')

        self.h2('9.3. RBAC + Redis Permission Cache')
        self.body('Mô hình phân quyền:')
        self.code(
            'User (1) ---< (N) UserRole (N) >--- (1) Role\n'
            'Role (1) ---< (N) RolePermission (N) >--- (1) Permission\n'
            '\n'
            'Ví dụ:\n'
            '  User "admin" -> Role "ROLE_ADMIN" -> [USER_READ, USER_WRITE, USER_DELETE,\n'
            '                                       PRODUCT_READ, PRODUCT_WRITE, ...]\n'
            '  User "john"  -> Role "ROLE_USER"  -> [PRODUCT_READ, CATEGORY_READ, ORDER_CREATE]\n'
        )

        self.body('Luồng cache 2 lớp:', bold=True)
        self.bullets([
            'Tầng 1 – Caffeine (in-process, TTL 2 phút): Lookup nhanh nhất, mỗi JVM 1 cache riêng. Sống sót khi Redis down.',
            'Tầng 2 – Redis (shared, TTL 5 phút): Lưu dưới dạng SET (SADD/SMEMBERS), tránh rủi ro separator collision. Chia sẻ giữa mọi instance.',
            'Tầng 3 – Degraded mode: Khi cả Caffeine và Redis không có dữ liệu, service hoạt động ở chế độ roles-only.',
            'Warmup: Khi Auth Service khởi động, load toàn bộ role từ DB và ghi vào Redis.',
            'Invalidation: Khi admin thay đổi permission, gọi refreshRoleCache() hoặc invalidateRoleCache().',
        ])

        self.h2('9.4. Gateway Security Filter')
        self.body('JwtAuthenticationFilter trong API Gateway (Spring Cloud Gateway, reactive) thực hiện:')
        self.numbers([
            'Nhận request với header Authorization: Bearer {token}.',
            'Kiểm tra route có yêu cầu xác thực hay không (public vs protected).',
            'Giải mã và xác thực JWT (signature, expiry).',
            'Trích xuất claims: userId, username, jti, tokenVersion.',
            'Thêm header nội bộ: X-User-Id, X-User-Name, X-Token-Id, X-Token-Version.',
            'Forward request đến backend service tương ứng.',
        ])
        self.body('Các route công khai (không yêu cầu JWT):', bold=True)
        self.bullets([
            'POST /api/auth/register, /api/auth/login, /api/auth/refresh',
            'GET /api/auth/validate',
            'GET /api/products, /api/categories, /api/search (read-only, public)',
        ])

        self.h2('9.5. Token Revocation (4-layer validation)')
        self.body('Khi cần revoke token (logout, đổi mật khẩu, admin revoke, security breach), hệ thống áp dụng 4 lớp kiểm tra:')
        self.table_caption(9, '4-layer token validation')
        self.styled_table(
            ['Lớp', 'Kiểm tra', 'Nguồn', 'Lỗi khi fail'],
            [
                ['1', 'Signature hợp lệ', 'JWT secret key', 'Invalid signature'],
                ['2', 'Chưa hết hạn', 'exp claim', 'Token expired'],
                ['3', 'Không bị blacklist', 'Redis (fallback DB)', 'Token revoked'],
                ['4', 'tokenVersion khớp', 'Auth DB users.token_version', 'Tokens revoked (version mismatch)'],
            ]
        )
        self.body('Cơ chế revoke:')
        self.bullets([
            'Logout: Thêm jti vào Redis blacklist với TTL = remaining token lifetime + ghi DB.',
            'Revoke all: Tăng users.token_version - mọi JWT cũ bị reject ở lớp 4.',
            'Refresh token rotation: Mỗi lần refresh, token cũ revoked + token mới tạo.',
            'Reuse detection: Nếu token đã revoked mà vẫn được dùng - revoke cả family.',
            'Admin revoke: Call endpoint /revoke-all -> tăng tokenVersion cho user bất kỳ.',
        ])

        self.h2('9.6. Circuit Breaker & Rate Limiting')
        self.table_caption(9, 'Cấu hình Circuit Breaker (Resilience4J)')
        self.styled_table(
            ['Thuộc tính', 'Giá trị', 'Mô tả'],
            [
                ['Failure rate threshold', '50%', 'Mở circuit khi tỷ lệ lỗi >= 50%'],
                ['Wait duration (open)', '5 giây', 'Thời gian chờ trước khi chuyển half-open'],
                ['Sliding window size', '10 request', 'Cửa sổ trượt đánh giá tỷ lệ lỗi'],
                ['Permitted calls (half-open)', '3', 'Số request thử nghiệm'],
                ['Timeout', '3 giây', 'Timeout cho mỗi call'],
                ['Fallback', 'FallbackController', 'Trả response mặc định khi circuit open'],
            ]
        )
        self.body('Rate Limiting qua Redis (dự kiến): giới hạn 100 request/phút cho mỗi IP; 1000 request/phút cho user đã login.')

        self.h2('9.7. Các biện pháp bảo mật khác')
        self.bullets([
            'CORS Configuration: Whitelist origin, method, headers cụ thể trong Gateway.',
            'Input Validation: @Valid, @NotBlank, @Size, @Email trên DTO request.',
            'Global Exception Handler: Xử lý lỗi tập trung, không lộ stack trace ra response.',
            'HTTPS: Bắt buộc trong production.',
            'Secret Management: Dùng environment variables (${JWT_SECRET}), không hardcode trong code.',
            'Password Policy: Tối thiểu 8 ký tự, BCrypt với cost factor 10.',
            'Content Security Policy: Header CSP trong response của Gateway.',
            'SQL Injection: Spring Data JPA tự động parameterize query.',
        ])

    # ========== CHAPTER 10: TESTING ==========

    def add_chapter_10(self):
        self.h1('CHƯƠNG 10: KIỂM THỬ')

        self.h2('10.1. Chiến lược kiểm thử')
        self.body('Dự án áp dụng chiến lược kiểm thử theo mô hình kim tự tháp (Test Pyramid):')
        self.bullets([
            'Unit Test (70%): Test domain logic, value object, handler. Không phụ thuộc framework, chạy nhanh.',
            'Integration Test (25%): Test tích hợp controller - service - repository. Sử dụng H2 in-memory DB.',
            'End-to-End Test (5%): Test luồng hoàn chỉnh qua Gateway, dự kiến dùng TestContainers.',
        ])
        self.body('Framework sử dụng:')
        self.bullets([
            'JUnit 5: Framework test chính',
            'Mockito: Mock dependency',
            'AssertJ: Fluent assertion',
            'Spring Boot Test: @WebMvcTest, @DataJpaTest, @SpringBootTest',
            'spring-security-test: Test authentication/authorization',
        ])

        self.h2('10.2. Unit Test')
        self.body('Các thành phần chính được unit test:')
        self.table_caption(10, 'Unit test coverage theo module')
        self.styled_table(
            ['Module', 'Test class', 'Số test', 'Phạm vi'],
            [
                ['common-lib', 'AuthenticatedUserTest', '8',
                 'Roles, permissions, hasRole, hasPermission, backward-compatible constructor'],
                ['common-lib', 'RedisRolePermissionCacheServiceTest', '7',
                 'Redis Set lookup, Caffeine fallback, Redis down handling, multi-role merge'],
                ['auth-service', 'JwtTokenProviderTest', '2',
                 'JWT không chứa permissions, generate + validate'],
                ['auth-service', 'RolePermissionCacheWarmupTest', '7',
                 'Warmup Redis Sets, refresh, invalidate, empty role handling'],
                ['auth-service', 'AuthenticationApplicationServiceTest', '9',
                 'Register, login, refresh, logout, error handling'],
                ['catalog-service', 'Test product/category', '-',
                 'Domain logic, slug generation, category hierarchy'],
                ['order-service', 'OrderApplicationServiceTest, OrderFlowIntegrationTest', '-',
                 'Tạo đơn hàng, status transition, integration với inventory'],
                ['review-service', 'ReviewControllerTest', '10+',
                 'CRUD review, approval flow, permission check'],
            ]
        )

        self.h2('10.3. Integration Test')
        self.body('Integration test kiểm tra:')
        self.bullets([
            'Controller -> Service -> Repository flow với H2 in-memory.',
            'Spring Security filter chain với @WebMvcTest + @WithMockUser.',
            'JPA entity mapping và query performance.',
            'gRPC service endpoint với grpc-test.',
            'Event publishing và handling với @SpringBootTest.',
        ])

        self.h2('10.4. Coverage và chất lượng')
        self.body('Mục tiêu coverage:')
        self.bullets([
            'Domain layer: >= 80% (business logic quan trọng).',
            'Application layer (command/query handlers): >= 70%.',
            'Infrastructure layer: >= 50% (phần lớn là wrapper).',
            'Overall: >= 60%.',
        ])
        self.body('Tool: JaCoCo tích hợp với Maven, report xuất ra target/site/jacoco/index.html.')
        self.body('Chạy test: mvn test -pl {module} hoặc mvn test cho toàn dự án.')

    # ========== CHAPTER 11: OBSERVABILITY ==========

    def add_chapter_11(self):
        self.h1('CHƯƠNG 11: GIÁM SÁT VÀ VẬN HÀNH')

        self.h2('11.1. Structured Logging')
        self.body('Mọi service sử dụng Logback + Logstash encoder để xuất log dạng JSON, dễ dàng thu thập và phân tích bởi các công cụ như ELK stack.')
        self.body('Cấu hình pattern log:')
        self.code(
            '%d{yyyy-MM-dd HH:mm:ss} [%thread] [%X{correlationId}] %-5level %logger{36} - %msg%n\n'
            '\n'
            'Correlation ID: mỗi request có 1 ID duy nhất, truyền qua header X-Correlation-Id,\n'
            'giúp trace request xuyên các service.\n'
        )
        self.body('Log levels:')
        self.bullets([
            'ERROR: Lỗi nghiêm trọng cần xử lý ngay.',
            'WARN: Bất thường nhưng chưa fail (VD: Redis down, fallback).',
            'INFO: Sự kiện quan trọng (login, order created, payment success).',
            'DEBUG: Chi tiết luồng (chỉ bật ở dev).',
            'TRACE: Chi tiết nhất (hiếm khi dùng).',
        ])

        self.h2('11.2. Metrics với Prometheus')
        self.body('Mỗi service expose endpoint /actuator/prometheus với các metrics chuẩn từ Micrometer:')
        self.table_caption(11, 'Metrics quan trọng')
        self.styled_table(
            ['Metric', 'Loại', 'Mô tả'],
            [
                ['http.server.requests', 'Timer', 'Thời gian xử lý request HTTP'],
                ['jvm.memory.used', 'Gauge', 'Bộ nhớ JVM đang sử dụng'],
                ['jvm.threads.live', 'Gauge', 'Số thread đang chạy'],
                ['jdbc.connections.active', 'Gauge', 'Connection pool đang sử dụng'],
                ['hikaricp.connections', 'Gauge', 'Số connection trong pool'],
                ['resilience4j.circuitbreaker.state', 'Gauge', 'Trạng thái circuit breaker'],
                ['jwt.validation.success', 'Counter', 'Số token validate thành công'],
                ['jwt.validation.failure', 'Counter', 'Số token validate thất bại'],
                ['cache.gets', 'Counter', 'Số lần get từ Caffeine cache'],
                ['cache.evictions', 'Counter', 'Số lần eviction'],
            ]
        )
        self.body('Prometheus scrape các endpoint này mỗi 15 giây và lưu time-series data.')

        self.h2('11.3. Dashboard Grafana')
        self.body('Hệ thống có sẵn các dashboard Grafana cấu hình trong thư mục monitoring/grafana/dashboards:')
        self.bullets([
            'microservices-overview.json: Tổng quan toàn hệ thống (uptime, request rate, error rate, response time p95).',
            'JVM dashboard: Memory, GC, thread cho mỗi service.',
            'Database dashboard: Connection pool, query time, slow query.',
            'Security dashboard: Login success/fail rate, token validation errors, rate limit hits.',
        ])

        self.h2('11.4. Health Check & Actuator')
        self.body('Mọi service expose các endpoint Actuator:')
        self.table_caption(11, 'Actuator endpoints')
        self.styled_table(
            ['Endpoint', 'Mô tả'],
            [
                ['/actuator/health', 'Health check (UP/DOWN, chi tiết từng component)'],
                ['/actuator/info', 'Thông tin version, build, git commit'],
                ['/actuator/metrics', 'Danh sách metrics và giá trị hiện tại'],
                ['/actuator/prometheus', 'Metrics dạng Prometheus format'],
                ['/actuator/env', 'Biến môi trường (chỉ dev)'],
                ['/actuator/loggers', 'Thay đổi log level runtime'],
            ]
        )
        self.body('Kubernetes liveness/readiness probes trỏ đến /actuator/health/liveness và /actuator/health/readiness để tự động restart pod khi unhealthy.')

    # ========== CHAPTER 12: DEPLOYMENT ==========

    def add_chapter_12(self):
        self.h1('CHƯƠNG 12: TRIỂN KHAI')

        self.h2('12.1. Docker Compose')
        self.body('Hệ thống được chia thành 3 file Docker Compose tương ứng với 3 nhóm dịch vụ:')
        self.table_caption(12, 'Các file Docker Compose')
        self.styled_table(
            ['File', 'Mục đích', 'Services'],
            [
                ['docker-compose.yml', 'Hạ tầng core',
                 'PostgreSQL per service, Redis, PgAdmin'],
                ['docker-compose-infra.yml', 'Hạ tầng bổ sung',
                 'Kafka, Elasticsearch, Zookeeper (dự kiến)'],
                ['docker-compose-monitoring.yml', 'Giám sát',
                 'Prometheus, Grafana, Node Exporter'],
            ]
        )

        self.h2('12.2. Biến môi trường')
        self.table_caption(12, 'Biến môi trường chính')
        self.styled_table(
            ['Biến', 'Giá trị mặc định', 'Mô tả'],
            [
                ['REDIS_HOST', 'localhost', 'Redis host'],
                ['REDIS_PORT', '6379', 'Redis port'],
                ['REDIS_PASSWORD', '(empty)', 'Redis password'],
                ['POSTGRES_USER', 'postgres', 'Database username'],
                ['POSTGRES_PASSWORD', 'postgres', 'Database password'],
                ['JWT_SECRET', '(256-bit key)', 'JWT signing secret'],
                ['JWT_ACCESS_EXPIRY', '900000', 'Access token TTL (ms) = 15 phút'],
                ['JWT_REFRESH_EXPIRY', '604800000', 'Refresh token TTL (ms) = 7 ngày'],
                ['SPRING_PROFILES_ACTIVE', 'dev', 'Spring profile (dev / prod)'],
                ['EUREKA_URL', 'http://localhost:8761/eureka', 'Eureka registry URL'],
            ]
        )
        self.body('Quản lý secret: Trong production sử dụng Kubernetes Secret hoặc HashiCorp Vault; không commit secret vào git repository. Trong application.yml sử dụng cú pháp ${ENV_VAR:default} để fallback về giá trị mặc định khi env var chưa set.')

        self.h2('12.3. Các lệnh khởi động')
        self.table_caption(12, 'Các lệnh khởi động hệ thống')
        self.styled_table(
            ['Lệnh', 'Mô tả'],
            [
                ['docker compose up -d', 'Khởi động infrastructure (DB, Redis, monitoring)'],
                ['mvn clean install -DskipTests', 'Build toàn bộ project'],
                ['mvn spring-boot:run -pl auth-service', 'Chạy Auth Service'],
                ['mvn spring-boot:run -pl catalog-service', 'Chạy Catalog Service'],
                ['mvn spring-boot:run -pl api-gateway', 'Chạy API Gateway'],
                ['mvn test -pl {module}', 'Chạy test cho module cụ thể'],
                ['docker compose down -v', 'Dừng và xóa volumes'],
            ]
        )

        self.h2('12.4. Dự kiến: Kubernetes (K8s)')
        self.body('Trong giai đoạn tiếp theo, hệ thống sẽ được triển khai trên Kubernetes với các thành phần:')
        self.bullets([
            'Deployment cho mỗi service với replica count cấu hình được.',
            'Service (ClusterIP) cho giao tiếp nội bộ.',
            'Ingress Controller (NGINX) thay thế API Gateway cho routing bên ngoài.',
            'ConfigMap cho cấu hình không nhạy cảm.',
            'Secret cho JWT secret, database password.',
            'Horizontal Pod Autoscaler (HPA) tự động scale theo CPU/memory.',
            'Persistent Volume Claims (PVC) cho database storage.',
            'Helm Charts để quản lý deployment template.',
            'Istio service mesh cho mTLS và traffic management (tùy chọn).',
        ])

        self.h2('12.5. Dự kiến: CI/CD Pipeline')
        self.body('Dự kiến triển khai CI/CD với GitHub Actions:')
        self.numbers([
            'Code Push: Developer push code lên GitHub repository.',
            'Build: Maven build, Lombok annotation processing, tạo JAR.',
            'Unit Test: Chạy mvn test, fail pipeline nếu test fail.',
            'Code Quality: SonarQube scan để phát hiện code smell, bug, security hotspot.',
            'Security Scan: OWASP Dependency Check, SAST.',
            'Docker Build: Build Docker image, push lên registry.',
            'Deploy Staging: Tự động deploy lên K8s staging cluster.',
            'Integration Test: Chạy end-to-end test trên staging.',
            'Manual Approval: Reviewer approve để deploy lên production.',
            'Deploy Production: Rolling update với canary deployment.',
            'Monitor: Theo dõi metrics, alerts sau deploy; rollback tự động nếu error rate tăng đột biến.',
        ])

    # ========== CHAPTER 13: ROADMAP ==========

    def add_chapter_13(self):
        self.h1('CHƯƠNG 13: LỘ TRÌNH PHÁT TRIỂN')

        self.h2('13.1. Hiện trạng triển khai')
        self.body('Hiện tại, 16 business services đã hoàn thành phần code cơ bản với kiến trúc Hexagonal + DDD + CQRS nhất quán. Các tính năng đã implement:')
        self.bullets([
            'Xác thực và phân quyền với JWT + Redis permission cache + 4-layer validation.',
            'Quản lý sản phẩm, danh mục, biến thể, thuộc tính trong Catalog Service.',
            'Nghiệp vụ e-commerce cốt lõi: cart, order, payment, shipping, inventory.',
            'Tính năng tăng trưởng: review, voucher, wishlist, flash sale, analytics.',
            'Tính năng thông minh: search, recommendation (phiên bản đơn giản).',
            'Giám sát với Prometheus + Grafana dashboard.',
            'Unit test cho domain layer và security critical path.',
            'Docker Compose cho infrastructure.',
        ])

        self.h2('13.2. Công nghệ dự kiến bổ sung')
        self.table_caption(13, 'Công nghệ dự kiến bổ sung trong tương lai')
        self.styled_table(
            ['STT', 'Công nghệ', 'Mục đích', 'Ghi chú'],
            [
                ['1', 'Apache Kafka', 'Event streaming, async messaging',
                 'Thay thế Spring Event cho giao tiếp cross-service'],
                ['2', 'Elasticsearch', 'Full-text search, faceted search',
                 'Sync dữ liệu từ Catalog qua Kafka ProductCreatedEvent'],
                ['3', 'Python + FastAPI + ML', 'AI recommendation',
                 'Collaborative Filtering, Content-Based, Trending'],
                ['4', 'Kubernetes (K8s)', 'Container orchestration',
                 'Auto scale, self-healing, rolling update'],
                ['5', 'Helm', 'K8s package manager',
                 'Quản lý deployment template'],
                ['6', 'GitHub Actions', 'CI/CD',
                 'Build, test, deploy automation'],
                ['7', 'SonarQube', 'Code quality',
                 'Static analysis, coverage tracking'],
                ['8', 'OpenTelemetry + Jaeger', 'Distributed tracing',
                 'Theo dõi request xuyên services'],
                ['9', 'Vault', 'Secret management',
                 'Quản lý secret tập trung cho K8s'],
                ['10', 'NGINX Ingress', 'L7 load balancer',
                 'Thay Gateway trong môi trường K8s'],
            ]
        )

        self.h2('13.3. Lộ trình theo giai đoạn')
        self.table_caption(13, 'Lộ trình phát triển dự án')
        self.styled_table(
            ['Giai đoạn', 'Nội dung', 'Công nghệ', 'Trạng thái'],
            [
                ['Phase 1', 'Core services (Auth, Catalog, Gateway, Eureka)',
                 'Spring Boot, JWT, gRPC, H2', 'Hoàn thành'],
                ['Phase 2', 'Business services (16 services)',
                 'Spring Boot, PostgreSQL, Redis', 'Hoàn thành'],
                ['Phase 3', 'Refactor security (JWT + Redis permission cache)',
                 'Redis Sets, Caffeine, 4-layer validation', 'Hoàn thành'],
                ['Phase 4', 'Infrastructure & monitoring',
                 'Docker Compose, Prometheus, Grafana', 'Hoàn thành'],
                ['Phase 5', 'Testing & quality',
                 'JUnit 5, Mockito, JaCoCo', 'Đang triển khai'],
                ['Phase 6', 'Event-driven architecture',
                 'Apache Kafka, Saga Pattern', 'Dự kiến'],
                ['Phase 7', 'Search & AI',
                 'Elasticsearch, Python ML', 'Dự kiến'],
                ['Phase 8', 'DevOps & production readiness',
                 'Kubernetes, Helm, CI/CD, Vault', 'Dự kiến'],
                ['Phase 9', 'Observability nâng cao',
                 'OpenTelemetry, Jaeger, ELK', 'Dự kiến'],
            ]
        )

    # ========== APPENDIX ==========

    def add_appendix(self):
        self.h1('PHỤ LỤC')

        self.h2('A. Danh sách URL truy cập')
        self.table_caption(1, 'Danh sách URL truy cập các thành phần (dev environment)')
        self.styled_table(
            ['STT', 'Thành phần', 'URL', 'Ghi chú'],
            [
                ['1', 'API Gateway', 'http://localhost:8080', 'Điểm vào chính'],
                ['2', 'Swagger UI (Gateway)', 'http://localhost:8080/swagger-ui.html', 'Tổng hợp API'],
                ['3', 'Auth Service', 'http://localhost:8081', 'Xác thực'],
                ['4', 'Catalog Service', 'http://localhost:8083', 'Sản phẩm'],
                ['5', 'Eureka Dashboard', 'http://localhost:8761', 'Service registry'],
                ['6', 'PgAdmin', 'http://localhost:5050', 'admin@admin.com / admin'],
                ['7', 'Prometheus', 'http://localhost:9090', 'Metrics'],
                ['8', 'Grafana', 'http://localhost:3000', 'admin / admin'],
                ['9', 'H2 Console (dev)', 'http://localhost:{port}/h2-console', 'Chỉ dev'],
                ['10', 'Actuator health', 'http://localhost:{port}/actuator/health', 'Mỗi service'],
            ]
        )

        self.h2('B. Cấu hình mẫu')
        self.body('B.1. Docker Compose cho infrastructure (docker-compose.yml)', bold=True)
        self.code(
            'version: "3.8"\n'
            'services:\n'
            '  auth-db:\n'
            '    image: postgres:15-alpine\n'
            '    environment:\n'
            '      POSTGRES_DB: auth_db\n'
            '      POSTGRES_USER: postgres\n'
            '      POSTGRES_PASSWORD: postgres\n'
            '    ports: ["5432:5432"]\n'
            '    volumes: [auth-db-data:/var/lib/postgresql/data]\n'
            '\n'
            '  redis:\n'
            '    image: redis:7-alpine\n'
            '    ports: ["6379:6379"]\n'
            '\n'
            '  pgadmin:\n'
            '    image: dpage/pgadmin4:latest\n'
            '    environment:\n'
            '      PGADMIN_DEFAULT_EMAIL: admin@admin.com\n'
            '      PGADMIN_DEFAULT_PASSWORD: admin\n'
            '    ports: ["5050:80"]\n'
        )

        self.body('B.2. API Gateway Route Config (snippet)', bold=True)
        self.code(
            'spring:\n'
            '  cloud:\n'
            '    gateway:\n'
            '      routes:\n'
            '        - id: auth-service-public\n'
            '          uri: http://localhost:8081\n'
            '          predicates:\n'
            '            - Path=/api/auth/register,/api/auth/login,/api/auth/refresh\n'
            '        - id: auth-service-protected\n'
            '          uri: http://localhost:8081\n'
            '          predicates:\n'
            '            - Path=/api/auth/user/**,/api/auth/logout,\n'
            '                   /api/auth/revoke-all,/api/auth/roles/*/permissions\n'
            '          filters:\n'
            '            - name: JwtAuthenticationFilter\n'
        )

        self.body('B.3. JWT Configuration', bold=True)
        self.code(
            'jwt:\n'
            '  secret: ${JWT_SECRET:mySecretKeyForJWT...AtLeast256Bits}\n'
            '  expiration: 900000              # 15 phút (access token)\n'
            '  refresh-expiration: 604800000   # 7 ngày (refresh token)\n'
        )

        self.body('B.4. Role Permission Cache Service Registration', bold=True)
        self.code(
            '// common-lib: RedisRolePermissionCacheService\n'
            '// 2-layer cache: Caffeine (2 min) -> Redis SET (5 min) -> empty fallback\n'
            '\n'
            '@Bean\n'
            'public RolePermissionCacheService rolePermissionCacheService(\n'
            '    StringRedisTemplate redisTemplate) {\n'
            '    return new RedisRolePermissionCacheService(redisTemplate);\n'
            '}\n'
        )

    # ========== GENERATE ==========

    def generate(self, output_path):
        self.add_cover_page()
        self.add_toc()
        self.add_version_history()
        self.add_glossary()
        self.add_chapter_1()
        self.add_chapter_2()
        self.add_chapter_3()
        self.add_chapter_4()
        self.add_chapter_5()
        self.add_chapter_6()
        self.add_chapter_7()
        self.add_chapter_8()
        self.add_chapter_9()
        self.add_chapter_10()
        self.add_chapter_11()
        self.add_chapter_12()
        self.add_chapter_13()
        self.add_appendix()
        self.add_page_number()
        self.doc.save(output_path)


if __name__ == '__main__':
    generator = SpecDocumentGenerator()
    output = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                          'DacTa_MicroservicesPlatform.docx')
    generator.generate(output)
    print(f'Generated: {output}')
