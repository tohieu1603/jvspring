#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generator for Microservices Platform Specification Document (.docx)"""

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
        for tag, attrs in [('w:fldChar', {'w:fldCharType': 'begin'}), ('w:instrText', {'xml:space': 'preserve'}), ('w:fldChar', {'w:fldCharType': 'end'})]:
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
        if ch not in self.table_counters:
            self.table_counters[ch] = 0
        self.table_counters[ch] += 1
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f"Bang {ch}.{self.table_counters[ch]}: {text}")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.font.italic = True

    def figure_caption(self, ch, text):
        if ch not in self.figure_counters:
            self.figure_counters[ch] = 0
        self.figure_counters[ch] += 1
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f"Hinh {ch}.{self.figure_counters[ch]}: {text}")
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
        r = p.add_run('Phiên bản: 1.0\nCông nghệ: Spring Boot 3.4.1 | Spring Cloud 2024.0.0 | Java 21')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        for _ in range(4):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f'Ngày tạo: {datetime.now().strftime("%d/%m/%Y")}')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.italic = True
        self.doc.add_page_break()

    # ========== TOC (STATIC) ==========

    def _toc_entry(self, text, level=1, bold=False):
        p = self.doc.add_paragraph()
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.left_indent = Cm(1.0 * (level - 1))
        # Dot leader via tab stop
        tab_stops = p.paragraph_format.tab_stops
        tab_stops.add_tab_stop(Cm(14.0), alignment=2, leader=2)  # right-aligned, dot leader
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
            (2, False, '2.2. Mô hình kiến trúc Hexagonal'),
            (2, False, '2.3. Pattern CQRS'),
            (2, False, '2.4. Topology hệ thống'),
            (2, False, '2.5. Công nghệ sử dụng'),
            (1, True,  'CHƯƠNG 3: ĐẶC TẢ YÊU CẦU'),
            (2, False, '3.1. Yêu cầu chức năng'),
            (3, False, '3.1.1. Module Xác thực (Auth Service)'),
            (3, False, '3.1.2. Module Danh mục (Category Service)'),
            (3, False, '3.1.3. Module Sản phẩm (Product Service)'),
            (3, False, '3.1.4. Module Biến thể sản phẩm (Variant)'),
            (3, False, '3.1.5. Module Thuộc tính (Attribute)'),
            (3, False, '3.1.6. Module dự kiến phát triển'),
            (2, False, '3.2. Yêu cầu phi chức năng'),
            (1, True,  'CHƯƠNG 4: USE CASE'),
            (2, False, '4.1. Danh sách Actor'),
            (2, False, '4.2. Tổng hợp Use Case'),
            (2, False, '4.3. Chi tiết Use Case - Xác thực'),
            (2, False, '4.4. Chi tiết Use Case - Danh mục'),
            (2, False, '4.5. Chi tiết Use Case - Sản phẩm'),
            (1, True,  'CHƯƠNG 5: THIẾT KẾ CƠ SỞ DỮ LIỆU'),
            (2, False, '5.1. Tổng quan cơ sở dữ liệu'),
            (2, False, '5.2. Auth Service Database'),
            (3, False, '5.2.1. Bảng users'),
            (3, False, '5.2.2. Bảng roles'),
            (3, False, '5.2.3. Bảng permissions'),
            (3, False, '5.2.4. Bảng user_roles'),
            (3, False, '5.2.5. Bảng role_permissions'),
            (3, False, '5.2.6. Bảng refresh_tokens'),
            (2, False, '5.3. Category Service Database'),
            (2, False, '5.4. Product Service Database'),
            (3, False, '5.4.1. Bảng products (SPU)'),
            (3, False, '5.4.2. Bảng variants (SKU)'),
            (3, False, '5.4.3. Bảng attrs'),
            (3, False, '5.4.4. Bảng attr_vals'),
            (3, False, '5.4.5. Bảng variant_attrs'),
            (2, False, '5.5. Quan hệ giữa các bảng'),
            (2, False, '5.6. Chỉ mục (Indexes)'),
            (1, True,  'CHƯƠNG 6: THIẾT KẾ API'),
            (2, False, '6.1. Quy ước chung'),
            (2, False, '6.2. Auth Service API'),
            (2, False, '6.3. Category Service API'),
            (2, False, '6.4. Product Service API'),
            (1, True,  'CHƯƠNG 7: LUỒNG XỬ LÝ'),
            (2, False, '7.1. Luồng đăng ký tài khoản'),
            (2, False, '7.2. Luồng đăng nhập'),
            (2, False, '7.3. Luồng xử lý request qua Gateway'),
            (2, False, '7.4. Luồng tạo sản phẩm'),
            (2, False, '7.5. Luồng làm mới token'),
            (1, True,  'CHƯƠNG 8: GIAO TIẾP GIỮA CÁC SERVICE'),
            (2, False, '8.1. Tổng quan'),
            (2, False, '8.2. Ma trận giao tiếp'),
            (2, False, '8.3. gRPC Service Definitions'),
            (2, False, '8.4. Dự kiến: Message Queue (Kafka)'),
            (1, True,  'CHƯƠNG 9: BẢO MẬT'),
            (2, False, '9.1. Tổng quan bảo mật'),
            (2, False, '9.2. JWT (JSON Web Token)'),
            (2, False, '9.3. RBAC (Role-Based Access Control)'),
            (2, False, '9.4. Gateway Security Filter'),
            (2, False, '9.5. Circuit Breaker'),
            (2, False, '9.6. Các biện pháp bảo mật khác'),
            (1, True,  'CHƯƠNG 10: TRIỂN KHAI'),
            (2, False, '10.1. Docker Compose'),
            (2, False, '10.2. Biến môi trường'),
            (2, False, '10.3. Các lệnh khởi động'),
            (2, False, '10.4. Dự kiến: Kubernetes (K8s)'),
            (2, False, '10.5. Dự kiến: CI/CD Pipeline'),
            (1, True,  'CHƯƠNG 11: CÔNG NGHỆ DỰ KIẾN BỔ SUNG'),
            (2, False, '11.1. AI Gợi ý Sản phẩm (Python)'),
            (2, False, '11.2. Apache Kafka'),
            (2, False, '11.3. Redis'),
            (2, False, '11.4. Elasticsearch'),
            (2, False, '11.5. Tổng hợp lộ trình phát triển'),
            (1, True,  'PHỤ LỤC'),
            (2, False, 'A. Danh sách URL truy cập'),
            (2, False, 'B. Cấu hình mẫu (Configuration Samples)'),
        ]

        for level, bold, text in toc:
            self._toc_entry(text, level, bold)

        self.doc.add_page_break()

    # ========== LICH SU PHIEN BAN ==========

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
                ['1.0', datetime.now().strftime('%d/%m/%Y'), 'Dev Team', 'Tạo tài liệu đặc tả ban đầu, bao gồm 11 chương và phụ lục.'],
                ['1.1', '(Dự kiến)', 'Dev Team', 'Bổ sung Inventory Service, Cart Service, Order Service.'],
                ['1.2', '(Dự kiến)', 'Dev Team', 'Bổ sung AI Recommendation, Kafka, Elasticsearch.'],
                ['1.3', '(Dự kiến)', 'Dev Team', 'Bổ sung Kubernetes deployment, CI/CD pipeline.'],
            ]
        )
        self.doc.add_page_break()

    # ========== BANG CHU THICH TU NGU ==========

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
            ['STT', 'Thuật ngữ / Viết tắt', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'API', 'Application Programming Interface', 'Giao diện lập trình ứng dụng, cho phép các hệ thống giao tiếp với nhau.'],
                ['2', 'API Gateway', '-', 'Điểm vào duy nhất của hệ thống, tiếp nhận mọi request từ client và định tuyến đến service tương ứng.'],
                ['3', 'REST / RESTful', 'Representational State Transfer', 'Kiến trúc API sử dụng HTTP methods (GET, POST, PUT, DELETE) để thao tác tài nguyên.'],
                ['4', 'gRPC', 'Google Remote Procedure Call', 'Giao thức giao tiếp hiệu năng cao sử dụng HTTP/2 và Protobuf, dùng cho giao tiếp nội bộ giữa services.'],
                ['5', 'Protobuf', 'Protocol Buffers', 'Định dạng serialize dữ liệu nhị phân của Google, nhỏ gọn và nhanh hơn JSON.'],
                ['6', 'JWT', 'JSON Web Token', 'Chuẩn xác thực không trạng thái (stateless), token được ký số và chứa thông tin user.'],
                ['7', 'RBAC', 'Role-Based Access Control', 'Mô hình phân quyền dựa trên vai trò: User -> Role -> Permission.'],
                ['8', 'BCrypt', '-', 'Thuật toán mã hóa mật khẩu một chiều (hash), không thể giải mã ngược.'],
                ['9', 'HMAC-SHA-512', 'Hash-based Message Authentication Code', 'Thuật toán ký JWT token, đảm bảo tính toàn vẹn và xác thực nguồn gốc.'],
                ['10', 'OAuth 2.0', 'Open Authorization', 'Chuẩn ủy quyền cho phép ứng dụng truy cập tài nguyên thay mặt người dùng.'],
            ]
        )

        self.body('2. Thuật ngữ kiến trúc', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ / Viết tắt', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'Microservices', '-', 'Kiến trúc chia hệ thống thành các service nhỏ, độc lập, có thể triển khai riêng.'],
                ['2', 'CQRS', 'Command Query Responsibility Segregation', 'Pattern phân tách luồng ghi (Command) và đọc (Query) dữ liệu.'],
                ['3', 'DDD', 'Domain-Driven Design', 'Phương pháp thiết kế phần mềm tập trung vào mô hình nghiệp vụ (domain model).'],
                ['4', 'Hexagonal Architecture', 'Ports & Adapters', 'Kiến trúc tách biệt domain logic khỏi infrastructure, giao tiếp qua port/adapter.'],
                ['5', 'Aggregate', '-', 'Nhóm các entity và value object được xử lý như một đơn vị thống nhất (DDD).'],
                ['6', 'Value Object', '-', 'Đối tượng bất biến (immutable), được xác định bởi giá trị chứ không phải identity.'],
                ['7', 'Repository', '-', 'Pattern cung cấp giao diện truy xuất dữ liệu, ẩn đi chi tiết persistence.'],
                ['8', 'Circuit Breaker', '-', 'Cơ chế ngắt mạch: khi service lỗi liên tục, tạm dừng gọi để tránh cascading failure.'],
                ['9', 'Service Discovery', '-', 'Cơ chế tự động phát hiện và đăng ký các service trong hệ thống phân tán.'],
                ['10', 'Event-Driven', '-', 'Kiến trúc giao tiếp qua sự kiện (event), các service lắng nghe và phản hồi event.'],
            ]
        )

        self.body('3. Thuật ngữ sản phẩm', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ / Viết tắt', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'SPU', 'Standard Product Unit', 'Đơn vị sản phẩm chuẩn - đại diện cho một sản phẩm (VD: "Áo thun Nike").'],
                ['2', 'SKU', 'Stock Keeping Unit', 'Đơn vị quản lý kho - biến thể của sản phẩm (VD: "Áo thun Nike - Đỏ - Size L").'],
                ['3', 'Slug', '-', 'Chuỗi URL-friendly từ tên sản phẩm (VD: "ao-thun-nike-abc123").'],
                ['4', 'Variant', '-', 'Biến thể sản phẩm, là một SKU cụ thể với thuộc tính riêng (màu, size, giá).'],
                ['5', 'Attribute', '-', 'Thuộc tính sản phẩm (VD: Màu sắc, Kích cỡ, Chất liệu).'],
            ]
        )

        self.body('4. Thuật ngữ hạ tầng', bold=True)
        self.styled_table(
            ['STT', 'Thuật ngữ / Viết tắt', 'Tên đầy đủ', 'Giải thích'],
            [
                ['1', 'Docker', '-', 'Nền tảng đóng gói ứng dụng vào container để triển khai nhất quán.'],
                ['2', 'K8s', 'Kubernetes', 'Hệ thống điều phối container, tự động scale, deploy, quản lý.'],
                ['3', 'CI/CD', 'Continuous Integration / Continuous Deployment', 'Quy trình tự động: build, test, deploy code liên tục.'],
                ['4', 'Kafka', 'Apache Kafka', 'Nền tảng streaming sự kiện phân tán, message queue hiệu năng cao.'],
                ['5', 'Redis', '-', 'Cơ sở dữ liệu in-memory, dùng cho cache, session, rate limiting.'],
                ['6', 'Elasticsearch', '-', 'Công cụ tìm kiếm và phân tích dữ liệu phân tán, hỗ trợ full-text search.'],
                ['7', 'Eureka', 'Netflix Eureka', 'Service registry - nơi các service đăng ký và tìm kiếm lẫn nhau.'],
                ['8', 'PgAdmin', '-', 'Công cụ quản trị PostgreSQL qua giao diện web.'],
                ['9', 'Resilience4J', '-', 'Thư viện Java hỗ trợ circuit breaker, retry, rate limiter.'],
                ['10', 'MapStruct', '-', 'Thư viện Java sinh code mapping tự động giữa DTO và Entity.'],
            ]
        )

        self.doc.add_page_break()

    # ========== CHAPTER 1: TONG QUAN DU AN ==========

    def add_chapter_1(self):
        self.h1('CHƯƠNG 1: TỔNG QUAN DỰ ÁN')

        self.h2('1.1. Giới thiệu')
        self.body('Tài liệu này trình bày đặc tả chi tiết cho dự án "Hệ thống Thương mại Điện tử Kiến trúc Microservices" (Microservices E-Commerce Platform). Dự án xây dựng một nền tảng thương mại điện tử hiện đại sử dụng kiến trúc microservices, cho phép triển khai độc lập, mở rộng linh hoạt và bảo trì dễ dàng.')
        self.body('Hệ thống được thiết kế theo các nguyên tắc:')
        self.bullets([
            'Kiến trúc Microservices: Mỗi chức năng kinh doanh được tách thành một service độc lập.',
            'Hexagonal Architecture (Ports & Adapters): Tách biệt logic nghiệp vụ khỏi chi tiết kỹ thuật.',
            'CQRS (Command Query Responsibility Segregation): Phân tách luồng ghi và đọc dữ liệu.',
            'Domain-Driven Design (DDD): Mô hình hóa nghiệp vụ bằng Aggregate, Value Object, Repository.',
            'API Gateway Pattern: Điểm vào duy nhất cho mọi request từ client.',
            'Service Discovery: Tự động phát hiện và quản lý các service trong hệ thống.',
        ])

        self.h2('1.2. Mục tiêu dự án')
        self.body('Dự án hướng tới các mục tiêu chính sau:')
        self.numbers([
            'Xây dựng nền tảng thương mại điện tử có khả năng mở rộng cao (high scalability).',
            'Áp dụng kiến trúc microservices để đảm bảo tính độc lập giữa các module.',
            'Triển khai xác thực và phân quyền tập trung bằng JWT và RBAC.',
            'Hỗ trợ giao tiếp giữa các service qua REST và gRPC.',
            'Xây dựng API Gateway với circuit breaker, rate limiting và load balancing.',
            'Tích hợp Docker và Kubernetes cho triển khai tự động.',
            'Dự kiến tích hợp AI gợi ý sản phẩm, Kafka message queue, Elasticsearch tìm kiếm.',
        ])

        self.h2('1.3. Phạm vi dự án')
        self.body('Phạm vi hiện tại và dự kiến của dự án:')
        self.table_caption(1, 'Phạm vi các module trong dự án')
        self.styled_table(
            ['STT', 'Module/Service', 'Trạng thái', 'Mô tả'],
            [
                ['1', 'API Gateway', 'Đã hoàn thành', 'Định tuyến request, JWT filter, circuit breaker'],
                ['2', 'Eureka Server', 'Đã hoàn thành', 'Service discovery và registry'],
                ['3', 'Auth Service', 'Đã hoàn thành', 'Xác thực, phân quyền, quản lý token JWT'],
                ['4', 'Category Service', 'Đã hoàn thành', 'Quản lý danh mục sản phẩm phân cấp'],
                ['5', 'Product Service', 'Đã hoàn thành', 'Quản lý sản phẩm, biến thể, thuộc tính'],
                ['6', 'Common Library', 'Đã hoàn thành', 'Thư viện dùng chung (exception, logging, DTO)'],
                ['7', 'Inventory Service', 'Dự kiến', 'Quản lý tồn kho'],
                ['8', 'Cart Service', 'Dự kiến', 'Quản lý giỏ hàng'],
                ['9', 'Order Service', 'Dự kiến', 'Quản lý đơn hàng'],
                ['10', 'AI Recommendation', 'Dự kiến', 'Gợi ý sản phẩm bằng Python/ML'],
                ['11', 'Notification Service', 'Dự kiến', 'Thông báo qua email, push notification'],
            ]
        )

        self.h2('1.4. Đối tượng sử dụng')
        self.table_caption(1, 'Các đối tượng sử dụng hệ thống')
        self.styled_table(
            ['STT', 'Đối tượng', 'Mô tả', 'Quyền hạn'],
            [
                ['1', 'Admin', 'Quản trị viên hệ thống', 'Toàn quyền: quản lý user, sản phẩm, danh mục, đơn hàng, báo cáo'],
                ['2', 'User (Khach hang)', 'Người dùng đã đăng ký', 'Xem sản phẩm, giỏ hàng, đặt hàng, xem lịch sử'],
                ['3', 'Guest (Khach)', 'Người dùng chưa đăng ký', 'Xem sản phẩm, tìm kiếm, đăng ký tài khoản'],
                ['4', 'Service (Hệ thống)', 'Các microservice nội bộ', 'Giao tiếp nội bộ qua gRPC và REST'],
            ]
        )

        self.h2('1.5. Cấu trúc tài liệu')
        self.body('Tài liệu được tổ chức thành các chương như sau:')
        self.table_caption(1, 'Cấu trúc nội dung tài liệu')
        self.styled_table(
            ['Chương', 'Tên chương', 'Nội dung'],
            [
                ['1', 'Tổng quan dự án', 'Giới thiệu, mục tiêu, phạm vi, đối tượng sử dụng'],
                ['2', 'Kiến trúc hệ thống', 'Kiến trúc tổng thể, hexagonal, CQRS, topology, công nghệ'],
                ['3', 'Đặc tả yêu cầu', 'Yêu cầu chức năng và phi chức năng'],
                ['4', 'Use Case', 'Biểu đồ và đặc tả chi tiết use case'],
                ['5', 'Thiết kế CSDL', 'ERD, các bảng dữ liệu chi tiết'],
                ['6', 'Thiết kế API', 'RESTful API endpoints, request/response'],
                ['7', 'Luồng xử lý', 'Sequence diagram các luồng chính'],
                ['8', 'Giao tiếp giữa các service', 'gRPC, proto definitions, ma trận giao tiếp'],
                ['9', 'Bảo mật', 'JWT, RBAC, gateway security'],
                ['10', 'Triển khai', 'Docker, K8s, CI/CD'],
                ['11', 'Công nghệ dự kiến bổ sung', 'AI, Kafka, Redis, Elasticsearch'],
            ]
        )

    # ========== CHAPTER 2: KIEN TRUC HE THONG ==========

    def add_chapter_2(self):
        self.h1('CHƯƠNG 2: KIẾN TRÚC HỆ THỐNG')

        self.h2('2.1. Kiến trúc tổng thể')
        self.body('Hệ thống sử dụng kiến trúc Microservices với API Gateway làm điểm vào duy nhất. Mỗi service hoạt động độc lập, có cơ sở dữ liệu riêng (Database per Service) và giao tiếp qua REST API hoặc gRPC.')
        self.body('Sơ đồ kiến trúc tổng thể:')
        self.code(
            '+------------------+\n'
            '|     Client       |  (Web/Mobile App)\n'
            '+--------+---------+\n'
            '         |\n'
            '         v\n'
            '+--------+---------+\n'
            '|   API Gateway    |  Port 8080\n'
            '|  (Spring Cloud   |  - JWT Authentication Filter\n'
            '|   Gateway)       |  - Circuit Breaker (Resilience4J)\n'
            '+--+----+----+--+--+  - Route Configuration\n'
            '   |    |    |  |\n'
            '   v    v    v  v\n'
            '+------+ +------+ +------+ +------+\n'
            '| Auth | | Cate | | Prod | |Eureka|\n'
            '| Svc  | | gory | | uct  | |Server|\n'
            '| 8081 | | 8082 | | 8083 | | 8761 |\n'
            '+--+---+ +--+---+ +--+---+ +------+\n'
            '   |         |        |\n'
            '   v         v        v\n'
            '+------+ +------+ +------+\n'
            '|AuthDB| |CatDB | |ProdDB|\n'
            '|Postgr| |Postgr| |Postgr|\n'
            '| 5432 | | 5435 | | 5434 |\n'
            '+------+ +------+ +------+\n'
        )
        self.figure_caption(2, 'Sơ đồ kiến trúc tổng thể hệ thống Microservices')

        self.h2('2.2. Mô hình kiến trúc Hexagonal')
        self.body('Mỗi service được thiết kế theo kiến trúc Hexagonal (Ports & Adapters), đảm bảo logic nghiệp vụ (domain) không phụ thuộc vào bất kỳ framework hay công nghệ cụ thể nào.')
        self.body('Cấu trúc thư mục của mỗi service:')
        self.code(
            'src/main/java/com/example/{service}/\n'
            '+-- interfaces/rest/          <-- Adapters (REST Controllers)\n'
            '|   +-- XxxController.java\n'
            '|   +-- dto/request/\n'
            '|   +-- dto/response/\n'
            '+-- application/              <-- Application Layer (Use Cases)\n'
            '|   +-- XxxApplicationService.java\n'
            '|   +-- command/              <-- CQRS Commands + Handlers\n'
            '|   +-- query/                <-- CQRS Queries + Handlers\n'
            '|   +-- dto/\n'
            '+-- domain/                   <-- Domain Layer (Business Logic)\n'
            '|   +-- model/\n'
            '|   +-- repository/           <-- Port (Interface)\n'
            '|   +-- service/\n'
            '|   +-- event/\n'
            '|   +-- vo/                   <-- Value Objects\n'
            '+-- infrastructure/           <-- Adapters (Technical)\n'
            '    +-- persistence/          <-- JPA Entities + Repositories\n'
            '    +-- security/\n'
            '    +-- grpc/\n'
            '    +-- config/\n'
        )
        self.figure_caption(2, 'Cấu trúc thư mục theo Hexagonal Architecture')

        self.h2('2.3. Pattern CQRS')
        self.body('Hệ thống áp dụng pattern CQRS để phân tách luồng xử lý Command (ghi dữ liệu) và Query (đọc dữ liệu). Mỗi luồng có handler riêng biệt.')
        self.table_caption(2, 'Ví dụ CQRS trong Auth Service')
        self.styled_table(
            ['Loại', 'Tên', 'Mô tả'],
            [
                ['Command', 'RegisterUserCommand', 'Đăng ký người dùng mới'],
                ['Command', 'LoginCommand', 'Đăng nhập và tạo JWT token'],
                ['Command', 'RefreshTokenCommand', 'Làm mới access token'],
                ['Command', 'LogoutCommand', 'Đăng xuất, hủy refresh token'],
                ['Query', 'GetUserByIdQuery', 'Truy vấn thông tin user theo ID'],
                ['Query', 'ValidateTokenQuery', 'Kiểm tra tính hợp lệ của JWT token'],
                ['Query', 'CheckPermissionQuery', 'Kiểm tra quyền của user'],
                ['Query', 'CheckRoleQuery', 'Kiểm tra vai trò của user'],
            ]
        )

        self.h2('2.4. Topology hệ thống')
        self.table_caption(2, 'Danh sách service và cấu hình port')
        self.styled_table(
            ['STT', 'Service', 'HTTP Port', 'gRPC Port', 'Database Port', 'Mô tả'],
            [
                ['1', 'API Gateway', '8080', '-', '-', 'Định tuyến, JWT filter, circuit breaker'],
                ['2', 'Eureka Server', '8761', '-', '-', 'Service discovery'],
                ['3', 'Auth Service', '8081', '9091', '5432', 'Xác thực, phân quyền'],
                ['4', 'Category Service', '8082', '9082', '5435', 'Quản lý danh mục'],
                ['5', 'Product Service', '8083', '-', '5434', 'Quản lý sản phẩm'],
                ['6', 'Redis', '6379', '-', '-', 'Cache, rate limiting'],
                ['7', 'PgAdmin', '5050', '-', '-', 'Quản lý database'],
                ['8', 'Inventory Service', '8084 (DK)', '-', '-', 'Tồn kho (dự kiến)'],
                ['9', 'Cart Service', '8085 (DK)', '-', '-', 'Giỏ hàng (dự kiến)'],
                ['10', 'Order Service', '8086 (DK)', '-', '-', 'Đơn hàng (dự kiến)'],
            ]
        )

        self.h2('2.5. Công nghệ sử dụng')
        self.table_caption(2, 'Công nghệ sử dụng trong dự án')
        self.styled_table(
            ['Nhóm', 'Công nghệ', 'Phiên bản', 'Mục đích'],
            [
                ['Backend Framework', 'Spring Boot', '3.4.1', 'Framework chính'],
                ['Cloud', 'Spring Cloud', '2024.0.0', 'Microservices infrastructure'],
                ['Ngôn ngữ', 'Java', '21 (LTS)', 'Ngôn ngữ lập trình chính'],
                ['Build Tool', 'Maven', '3.x', 'Quản lý dependency, build'],
                ['ORM', 'Spring Data JPA', '-', 'Truy xuất dữ liệu'],
                ['Bảo mật', 'Spring Security', '-', 'Xác thực, phân quyền'],
                ['JWT', 'JJWT', '0.12.6', 'Tạo và xác thực JWT token'],
                ['API Gateway', 'Spring Cloud Gateway', '-', 'Định tuyến, filter'],
                ['Circuit Breaker', 'Resilience4J', '-', 'Xử lý lỗi, fault tolerance'],
                ['Service Discovery', 'Eureka', '-', 'Đăng ký và phát hiện service'],
                ['gRPC', 'gRPC-Java', '1.74.0', 'Giao tiếp nội bộ giữa services'],
                ['Protobuf', 'Protocol Buffers', '4.31.1', 'Định nghĩa gRPC message'],
                ['API Docs', 'SpringDoc OpenAPI', '2.6.0', 'Swagger UI documentation'],
                ['Mapping', 'MapStruct', '1.6.3', 'DTO mapping tự động'],
                ['Utility', 'Lombok', '1.18.36', 'Giảm boilerplate code'],
                ['Logging', 'Logback + Logstash', '8.0', 'Structured logging (JSON)'],
                ['Metrics', 'Micrometer', '1.14.2', 'Thu thập metrics, Prometheus'],
                ['Database', 'PostgreSQL', '15', 'Cơ sở dữ liệu chính (production)'],
                ['Database (Dev)', 'H2', '-', 'Cơ sở dữ liệu in-memory (dev)'],
                ['Cache', 'Redis', '7', 'Cache, rate limiting, session'],
                ['Container', 'Docker + Compose', '-', 'Đóng gói và triển khai'],
                ['DB Admin', 'PgAdmin', '-', 'Quản lý database qua web UI'],
            ]
        )

        self.body('Công nghệ dự kiến bổ sung trong tương lai:', bold=True)
        self.table_caption(2, 'Công nghệ dự kiến bổ sung')
        self.styled_table(
            ['STT', 'Công nghệ', 'Mục đích', 'Ghi chú'],
            [
                ['1', 'Apache Kafka', 'Message queue, event streaming', 'Giao tiếp bất đồng bộ giữa services'],
                ['2', 'Elasticsearch', 'Full-text search', 'Tìm kiếm sản phẩm nâng cao'],
                ['3', 'Python + ML', 'AI gợi ý sản phẩm', 'Recommendation engine'],
                ['4', 'Kubernetes (K8s)', 'Container orchestration', 'Tự động scale, deploy'],
                ['5', 'CI/CD Pipeline', 'Triển khai tự động', 'GitHub Actions / Jenkins'],
                ['6', 'Zipkin/Jaeger', 'Distributed tracing', 'Theo dõi request xuyên services'],
            ]
        )

    # ========== CHAPTER 3: DAC TA YEU CAU ==========

    def add_chapter_3(self):
        self.h1('CHƯƠNG 3: ĐẶC TẢ YÊU CẦU')

        self.h2('3.1. Yêu cầu chức năng')

        self.h3('3.1.1. Module Xác thực (Auth Service)')
        self.table_caption(3, 'Yêu cầu chức năng - Module Xác thực')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-01', 'Đăng ký tài khoản', 'Người dùng có thể đăng ký tài khoản với username, email, password, họ tên. Hệ thống kiểm tra trùng lặp username/email, mã hóa password bằng BCrypt.', 'Cao'],
                ['FR-02', 'Đăng nhập', 'Người dùng đăng nhập bằng username và password. Hệ thống trả về access token (JWT) và refresh token.', 'Cao'],
                ['FR-03', 'Làm mới token', 'Client gửi refresh token để nhận access token mới khi token cũ hết hạn.', 'Cao'],
                ['FR-04', 'Xác thực token', 'Hệ thống xác thực tính hợp lệ của JWT token (chữ ký, thời gian hết hạn).', 'Cao'],
                ['FR-05', 'Đăng xuất', 'Người dùng đăng xuất, hệ thống xóa refresh token tương ứng trong database.', 'Cao'],
                ['FR-06', 'Xem thông tin user', 'Truy vấn thông tin chi tiết của người dùng theo userId.', 'Trung bình'],
                ['FR-07', 'Kiểm tra quyền', 'Kiểm tra người dùng có quyền (permission) cụ thể hay không.', 'Cao'],
                ['FR-08', 'Kiểm tra vai trò', 'Kiểm tra người dùng có vai trò (role) cụ thể hay không.', 'Cao'],
                ['FR-09', 'Khởi tạo dữ liệu mặc định', 'Tự động tạo tài khoản admin (admin/admin123) khi hệ thống khởi động lần đầu.', 'Cao'],
            ]
        )

        self.h3('3.1.2. Module Danh mục (Category Service)')
        self.table_caption(3, 'Yêu cầu chức năng - Module Danh mục')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-10', 'Tạo danh mục', 'Admin tạo danh mục mới với tên, mô tả, danh mục cha, thứ tự sắp xếp.', 'Cao'],
                ['FR-11', 'Cập nhật danh mục', 'Admin cập nhật thông tin danh mục đã tồn tại.', 'Cao'],
                ['FR-12', 'Xem chi tiết danh mục', 'Xem thông tin chi tiết một danh mục theo ID.', 'Cao'],
                ['FR-13', 'Danh sách danh mục', 'Lấy danh sách tất cả danh mục, hỗ trợ lọc theo trạng thái active.', 'Cao'],
                ['FR-14', 'Danh mục con', 'Lấy danh sách các danh mục con theo parentId.', 'Trung bình'],
                ['FR-15', 'Xóa danh mục', 'Admin xóa danh mục (soft delete hoặc hard delete).', 'Trung bình'],
                ['FR-16', 'Kích hoạt danh mục', 'Admin kích hoạt (activate) một danh mục đang inactive.', 'Trung bình'],
                ['FR-17', 'Vô hiệu hóa danh mục', 'Admin vô hiệu hóa (deactivate) một danh mục.', 'Trung bình'],
            ]
        )

        self.h3('3.1.3. Module Sản phẩm (Product Service)')
        self.table_caption(3, 'Yêu cầu chức năng - Module Sản phẩm')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-18', 'Tạo sản phẩm', 'Admin tạo sản phẩm (SPU) với tên, slug, mô tả, danh mục, thương hiệu, hình ảnh.', 'Cao'],
                ['FR-19', 'Cập nhật sản phẩm', 'Admin cập nhật thông tin sản phẩm.', 'Cao'],
                ['FR-20', 'Xem chi tiết sản phẩm', 'Xem thông tin sản phẩm kèm danh sách biến thể.', 'Cao'],
                ['FR-21', 'Tìm sản phẩm theo slug', 'Truy vấn sản phẩm qua URL-friendly slug.', 'Cao'],
                ['FR-22', 'Danh sách sản phẩm', 'Lấy danh sách sản phẩm có phân trang (page, size).', 'Cao'],
                ['FR-23', 'Sản phẩm theo danh mục', 'Lọc sản phẩm theo catId.', 'Cao'],
                ['FR-24', 'Tìm kiếm sản phẩm', 'Tìm kiếm sản phẩm theo từ khóa (query string).', 'Cao'],
                ['FR-25', 'Lấy nhiều sản phẩm', 'Lấy thông tin nhiều sản phẩm cùng lúc theo danh sách ID (batch).', 'Trung bình'],
                ['FR-26', 'Xóa sản phẩm', 'Admin xóa sản phẩm.', 'Trung bình'],
            ]
        )

        self.h3('3.1.4. Module Biến thể sản phẩm (Variant)')
        self.table_caption(3, 'Yêu cầu chức năng - Module Biến thể')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-27', 'Tạo biến thể', 'Tạo biến thể (SKU) cho sản phẩm với giá, giá gốc, giá khuyến mại, tồn kho, cân nặng.', 'Cao'],
                ['FR-28', 'Cập nhật biến thể', 'Cập nhật thông tin biến thể.', 'Cao'],
                ['FR-29', 'Xem biến thể', 'Xem chi tiết một biến thể.', 'Cao'],
                ['FR-30', 'Biến thể theo sản phẩm', 'Lấy tất cả biến thể của một sản phẩm.', 'Cao'],
                ['FR-31', 'Cập nhật tồn kho', 'Cập nhật số lượng tồn kho (stock) của biến thể.', 'Cao'],
                ['FR-32', 'Xóa biến thể', 'Xóa một biến thể.', 'Trung bình'],
            ]
        )

        self.h3('3.1.5. Module Thuộc tính (Attribute)')
        self.table_caption(3, 'Yêu cầu chức năng - Module Thuộc tính')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-33', 'Tạo thuộc tính', 'Tạo thuộc tính sản phẩm (VD: Màu sắc, Kích cỡ) với tên, loại, mô tả.', 'Cao'],
                ['FR-34', 'Thêm giá trị thuộc tính', 'Thêm giá trị cho thuộc tính (VD: Đỏ, Xanh cho Màu sắc).', 'Cao'],
                ['FR-35', 'Danh sách thuộc tính', 'Xem tất cả thuộc tính trong hệ thống.', 'Trung bình'],
                ['FR-36', 'Chi tiết thuộc tính', 'Xem chi tiết thuộc tính và các giá trị.', 'Trung bình'],
                ['FR-37', 'Xóa thuộc tính', 'Xóa thuộc tính và các giá trị liên quan.', 'Thấp'],
            ]
        )

        self.h3('3.1.6. Module dự kiến phát triển')
        self.table_caption(3, 'Yêu cầu chức năng - Module dự kiến')
        self.styled_table(
            ['Ma', 'Tên yêu cầu', 'Mô tả chi tiết', 'Độ ưu tiên'],
            [
                ['FR-38', 'Quản lý tồn kho', 'Theo dõi số lượng sản phẩm trong kho, cảnh báo hết hàng.', 'Cao'],
                ['FR-39', 'Quản lý giỏ hàng', 'Thêm/xóa/cập nhật sản phẩm trong giỏ hàng.', 'Cao'],
                ['FR-40', 'Đặt hàng', 'Tạo đơn hàng từ giỏ hàng, xử lý thanh toán.', 'Cao'],
                ['FR-41', 'Gợi ý sản phẩm (AI)', 'Sử dụng ML để gợi ý sản phẩm phù hợp cho người dùng.', 'Trung bình'],
                ['FR-42', 'Tìm kiếm nâng cao', 'Tìm kiếm full-text với Elasticsearch.', 'Trung bình'],
                ['FR-43', 'Thông báo', 'Gửi thông báo qua email, push khi có sự kiện (đặt hàng, giao hàng).', 'Trung bình'],
            ]
        )

        self.h2('3.2. Yêu cầu phi chức năng')
        self.table_caption(3, 'Yêu cầu phi chức năng')
        self.styled_table(
            ['Ma', 'Nhóm', 'Yêu cầu', 'Chi tiết'],
            [
                ['NFR-01', 'Hiệu năng', 'Thời gian phản hồi API < 500ms', 'Áp dụng cho 95% request trong điều kiện tải bình thường'],
                ['NFR-02', 'Khả năng mở rộng', 'Hỗ trợ scale horizontal', 'Mỗi service có thể scale độc lập, sử dụng container orchestration (K8s)'],
                ['NFR-03', 'Bảo mật', 'Xác thực JWT + RBAC', 'Mã hóa password BCrypt, JWT HS512, token hết hạn, HTTPS'],
                ['NFR-04', 'Sẵn sàng cao', 'Uptime >= 99.5%', 'Circuit breaker, retry mechanism, health check'],
                ['NFR-05', 'Khả năng bảo trì', 'Modular, clean code', 'Hexagonal architecture, CQRS, DDD, code review'],
                ['NFR-06', 'Giám sát', 'Logging và monitoring', 'Structured logging (JSON), Micrometer metrics, Prometheus'],
                ['NFR-07', 'Tương thích', 'RESTful API chuẩn', 'OpenAPI 3.0 documentation, versioning, CORS support'],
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
                ['1', 'Guest', 'Người dùng chưa đăng ký/đăng nhập', 'Xem sản phẩm, tìm kiếm, đăng ký tài khoản'],
                ['2', 'User', 'Khách hàng đã đăng nhập', 'Mua hàng, quản lý giỏ hàng, xem lịch sử đơn hàng'],
                ['3', 'Admin', 'Quản trị viên hệ thống', 'Quản lý sản phẩm, danh mục, user, đơn hàng'],
                ['4', 'System', 'Các microservice nội bộ', 'Giao tiếp gRPC, xác thực token nội bộ'],
            ]
        )

        self.h2('4.2. Tổng hợp Use Case')
        self.table_caption(4, 'Tổng hợp Use Case toàn hệ thống')
        self.styled_table(
            ['Mã UC', 'Tên Use Case', 'Actor', 'Module'],
            [
                ['UC-01', 'Đăng ký tài khoản', 'Guest', 'Auth'],
                ['UC-02', 'Đăng nhập', 'Guest, User, Admin', 'Auth'],
                ['UC-03', 'Làm mới token', 'User, Admin', 'Auth'],
                ['UC-04', 'Đăng xuất', 'User, Admin', 'Auth'],
                ['UC-05', 'Xem thông tin cá nhân', 'User, Admin', 'Auth'],
                ['UC-06', 'Kiểm tra quyền/vai trò', 'System', 'Auth'],
                ['UC-07', 'Tạo danh mục', 'Admin', 'Category'],
                ['UC-08', 'Cập nhật danh mục', 'Admin', 'Category'],
                ['UC-09', 'Xem danh sách danh mục', 'User, Admin, Guest', 'Category'],
                ['UC-10', 'Xóa danh mục', 'Admin', 'Category'],
                ['UC-11', 'Kích hoạt/Vô hiệu hóa danh mục', 'Admin', 'Category'],
                ['UC-12', 'Xem danh mục con', 'User, Admin, Guest', 'Category'],
                ['UC-13', 'Tạo sản phẩm', 'Admin', 'Product'],
                ['UC-14', 'Cập nhật sản phẩm', 'Admin', 'Product'],
                ['UC-15', 'Xem chi tiết sản phẩm', 'User, Admin, Guest', 'Product'],
                ['UC-16', 'Tìm kiếm sản phẩm', 'User, Admin, Guest', 'Product'],
                ['UC-17', 'Xóa sản phẩm', 'Admin', 'Product'],
                ['UC-18', 'Quản lý biến thể sản phẩm', 'Admin', 'Product'],
                ['UC-19', 'Cập nhật tồn kho biến thể', 'Admin', 'Product'],
                ['UC-20', 'Quản lý thuộc tính sản phẩm', 'Admin', 'Product'],
                ['UC-21', 'Quản lý giỏ hàng', 'User', 'Cart (DK)'],
                ['UC-22', 'Đặt hàng', 'User', 'Order (DK)'],
                ['UC-23', 'Xem gợi ý sản phẩm', 'User, Guest', 'AI (DK)'],
                ['UC-24', 'Tìm kiếm nâng cao', 'User, Admin, Guest', 'Search (DK)'],
            ]
        )

        self.h2('4.3. Chi tiết Use Case - Xác thực')
        # UC-01
        self.h3('UC-01: Đăng ký tài khoản')
        self.table_caption(4, 'Đặc tả Use Case UC-01')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-01'],
                ['Tên', 'Đăng ký tài khoản'],
                ['Actor', 'Guest'],
                ['Tiền điều kiện', 'Guest truy cập trang đăng ký. Username và email chưa tồn tại trong hệ thống.'],
                ['Luồng chính', '1. Guest nhập username, email, password, họ, tên.\n2. Hệ thống kiểm tra username chưa tồn tại.\n3. Hệ thống kiểm tra email chưa tồn tại.\n4. Hệ thống mã hóa password bằng BCrypt.\n5. Hệ thống tạo tài khoản với role mặc định (USER).\n6. Hệ thống trả về access token và refresh token.\n7. Guest trở thành User đã đăng nhập.'],
                ['Luồng thay thế', 'A1: Username đã tồn tại - hệ thống trả về lỗi 409.\nA2: Email đã tồn tại - hệ thống trả về lỗi 409.\nA3: Dữ liệu không hợp lệ - hệ thống trả về lỗi 400.'],
                ['Hậu điều kiện', 'Tài khoản mới được tạo trong database. User nhận được JWT token.'],
                ['Ghi chú', 'Password yêu cầu tối thiểu 6 ký tự.'],
            ]
        )
        # UC-02
        self.h3('UC-02: Đăng nhập')
        self.table_caption(4, 'Đặc tả Use Case UC-02')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-02'],
                ['Tên', 'Đăng nhập'],
                ['Actor', 'Guest, User, Admin'],
                ['Tiền điều kiện', 'Actor đã có tài khoản trong hệ thống.'],
                ['Luồng chính', '1. Actor nhập username và password.\n2. Hệ thống tìm user theo username.\n3. Hệ thống so sánh password với BCrypt hash.\n4. Hệ thống tạo access token (JWT, 1 giờ) và refresh token (7 ngày).\n5. Hệ thống lưu refresh token vào database.\n6. Hệ thống cập nhật thời gian lastLogin.\n7. Hệ thống trả về token và thông tin user.'],
                ['Luồng thay thế', 'A1: Username không tồn tại - lỗi 401.\nA2: Password sai - lỗi 401.\nA3: Tài khoản bị khóa - lỗi 403.'],
                ['Hậu điều kiện', 'Actor nhận được access token và refresh token.'],
                ['Ghi chú', 'Access token hết hạn sau 1 giờ. Refresh token hết hạn sau 7 ngày.'],
            ]
        )
        # UC-03
        self.h3('UC-03: Làm mới token')
        self.table_caption(4, 'Đặc tả Use Case UC-03')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-03'],
                ['Tên', 'Làm mới token (Refresh Token)'],
                ['Actor', 'User, Admin'],
                ['Tiền điều kiện', 'Actor có refresh token hợp lệ (chưa hết hạn).'],
                ['Luồng chính', '1. Client gửi refresh token đến endpoint /api/auth/refresh.\n2. Hệ thống tìm refresh token trong database.\n3. Hệ thống kiểm tra token chưa hết hạn.\n4. Hệ thống tạo access token mới.\n5. Hệ thống trả về access token mới.'],
                ['Luồng thay thế', 'A1: Refresh token không tồn tại - lỗi 401.\nA2: Refresh token đã hết hạn - xóa token, trả lỗi 401.'],
                ['Hậu điều kiện', 'Client nhận được access token mới.'],
                ['Ghi chú', 'Refresh token không thay đổi, chỉ tạo access token mới.'],
            ]
        )
        # UC-04
        self.h3('UC-04: Đăng xuất')
        self.table_caption(4, 'Đặc tả Use Case UC-04')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-04'],
                ['Tên', 'Đăng xuất'],
                ['Actor', 'User, Admin'],
                ['Tiền điều kiện', 'Actor đã đăng nhập (có access token hợp lệ).'],
                ['Luồng chính', '1. Client gửi request POST /api/auth/logout với Authorization header.\n2. Gateway xác thực JWT token.\n3. Hệ thống xóa refresh token của user trong database.\n4. Hệ thống trả về thông báo thành công.'],
                ['Luồng thay thế', 'A1: Token không hợp lệ - lỗi 401.'],
                ['Hậu điều kiện', 'Refresh token bị xóa. Client cần xóa access token phía client.'],
                ['Ghi chú', 'Access token vẫn còn hiệu lực cho đến khi hết hạn (stateless JWT).'],
            ]
        )

        self.h2('4.4. Chi tiết Use Case - Danh mục')
        # UC-07
        self.h3('UC-07: Tạo danh mục')
        self.table_caption(4, 'Đặc tả Use Case UC-07')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-07'],
                ['Tên', 'Tạo danh mục sản phẩm'],
                ['Actor', 'Admin'],
                ['Tiền điều kiện', 'Admin đã đăng nhập với quyền quản lý danh mục.'],
                ['Luồng chính', '1. Admin gửi request tạo danh mục (name, description, parentId, sortOrder).\n2. Gateway xác thực JWT và chuyển tiếp đến Category Service.\n3. Hệ thống kiểm tra tên danh mục chưa trùng lặp.\n4. Nếu có parentId, hệ thống kiểm tra danh mục cha tồn tại.\n5. Hệ thống tạo danh mục mới với trạng thái active = true.\n6. Hệ thống trả về thông tin danh mục vừa tạo.'],
                ['Luồng thay thế', 'A1: Tên danh mục đã tồn tại - lỗi 409.\nA2: Danh mục cha không tồn tại - lỗi 404.'],
                ['Hậu điều kiện', 'Danh mục mới được lưu trong database.'],
                ['Ghi chú', 'Hỗ trợ danh mục phân cấp (parent-child).'],
            ]
        )
        # UC-09
        self.h3('UC-09: Xem danh sách danh mục')
        self.table_caption(4, 'Đặc tả Use Case UC-09')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-09'],
                ['Tên', 'Xem danh sách danh mục'],
                ['Actor', 'User, Admin, Guest'],
                ['Tiền điều kiện', 'Actor đã xác thực (JWT token hợp lệ).'],
                ['Luồng chính', '1. Client gửi GET /api/categories (có thể truyền activeOnly=true).\n2. Gateway xác thực JWT.\n3. Category Service truy vấn danh sách danh mục.\n4. Hệ thống trả về danh sách danh mục (có thể lọc theo active).'],
                ['Luồng thay thế', 'A1: Không có danh mục nào - trả về danh sách rỗng.'],
                ['Hậu điều kiện', 'Client nhận được danh sách danh mục.'],
                ['Ghi chú', 'Tham số activeOnly mặc định là false (lấy tất cả).'],
            ]
        )

        self.h2('4.5. Chi tiết Use Case - Sản phẩm')
        # UC-13
        self.h3('UC-13: Tạo sản phẩm')
        self.table_caption(4, 'Đặc tả Use Case UC-13')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-13'],
                ['Tên', 'Tạo sản phẩm mới'],
                ['Actor', 'Admin'],
                ['Tiền điều kiện', 'Admin đã đăng nhập. Danh mục (catId) đã tồn tại.'],
                ['Luồng chính', '1. Admin gửi request tạo sản phẩm với thông tin đầy đủ.\n2. Gateway xác thực JWT và chuyển đến Product Service.\n3. Hệ thống tạo slug từ tên sản phẩm.\n4. Hệ thống kiểm tra slug chưa trùng lặp.\n5. Hệ thống gọi Category Service qua gRPC kiểm tra catId hợp lệ.\n6. Hệ thống tạo sản phẩm với status = ACTIVE.\n7. Hệ thống phát sự kiện ProductCreatedEvent.\n8. Hệ thống trả về thông tin sản phẩm.'],
                ['Luồng thay thế', 'A1: Slug đã tồn tại - lỗi 409.\nA2: Danh mục không tồn tại - lỗi 404.\nA3: Dữ liệu không hợp lệ - lỗi 400.'],
                ['Hậu điều kiện', 'Sản phẩm mới được lưu. Event ProductCreatedEvent được phát.'],
                ['Ghi chú', 'Sản phẩm (SPU) và biến thể (SKU) được quản lý riêng.'],
            ]
        )
        # UC-16
        self.h3('UC-16: Tìm kiếm sản phẩm')
        self.table_caption(4, 'Đặc tả Use Case UC-16')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-16'],
                ['Tên', 'Tìm kiếm sản phẩm'],
                ['Actor', 'User, Admin, Guest'],
                ['Tiền điều kiện', 'Actor đã xác thực.'],
                ['Luồng chính', '1. Client gửi GET /api/products/search?q=keyword.\n2. Gateway xác thực và chuyển đến Product Service.\n3. Hệ thống tìm kiếm sản phẩm theo từ khóa (tên, mô tả).\n4. Hệ thống trả về danh sách sản phẩm phù hợp.'],
                ['Luồng thay thế', 'A1: Không tìm thấy - trả về danh sách rỗng.'],
                ['Hậu điều kiện', 'Client nhận được kết quả tìm kiếm.'],
                ['Ghi chú', 'Dự kiến tích hợp Elasticsearch để tìm kiếm full-text nâng cao.'],
            ]
        )
        # UC-18
        self.h3('UC-18: Quản lý biến thể sản phẩm')
        self.table_caption(4, 'Đặc tả Use Case UC-18')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Mã Use Case', 'UC-18'],
                ['Tên', 'Quản lý biến thể sản phẩm (SKU)'],
                ['Actor', 'Admin'],
                ['Tiền điều kiện', 'Admin đã đăng nhập. Sản phẩm (SPU) đã tồn tại.'],
                ['Luồng chính', '1. Admin chọn sản phẩm cần quản lý biến thể.\n2. Admin tạo biến thể mới với: SKU, giá bán, giá gốc, giá khuyến mại, tồn kho, hình ảnh, cân nặng.\n3. Hệ thống kiểm tra SKU chưa trùng lặp.\n4. Hệ thống lưu biến thể và liên kết với sản phẩm.\n5. Admin có thể gán thuộc tính cho biến thể (VD: Màu=Đỏ, Size=L).'],
                ['Luồng thay thế', 'A1: SKU đã tồn tại - lỗi 409.\nA2: Sản phẩm không tồn tại - lỗi 404.'],
                ['Hậu điều kiện', 'Biến thể được tạo và liên kết với sản phẩm.'],
                ['Ghi chú', 'Mỗi sản phẩm có thể có nhiều biến thể. Mỗi biến thể có SKU duy nhất.'],
            ]
        )

    # ========== CHAPTER 5: THIET KE CSDL ==========

    def add_chapter_5(self):
        self.h1('CHƯƠNG 5: THIẾT KẾ CƠ SỞ DỮ LIỆU')

        self.h2('5.1. Tổng quan cơ sở dữ liệu')
        self.body('Hệ thống áp dụng nguyên tắc "Database per Service" - mỗi microservice có cơ sở dữ liệu riêng, đảm bảo tính độc lập và loose coupling giữa các service.')
        self.table_caption(5, 'Danh sách cơ sở dữ liệu')
        self.styled_table(
            ['STT', 'Database', 'Service', 'Loại', 'Port', 'Số bảng'],
            [
                ['1', 'auth_db', 'Auth Service', 'PostgreSQL 15', '5432', '6'],
                ['2', 'category_db', 'Category Service', 'PostgreSQL 15', '5435', '1'],
                ['3', 'product_db', 'Product Service', 'PostgreSQL 15', '5434', '5'],
            ]
        )
        self.body('Ghi chú: Trong môi trường phát triển (dev), hệ thống sử dụng H2 in-memory database. Trong môi trường production, sử dụng PostgreSQL 15 qua Docker.')

        self.h2('5.2. Auth Service Database')

        self.h3('5.2.1. Bảng users')
        self.table_caption(5, 'Cấu trúc bảng users')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'username', 'VARCHAR(50)', 'UNIQUE, NOT NULL', 'Tên đăng nhập'],
                ['3', 'email', 'VARCHAR(100)', 'UNIQUE, NOT NULL', 'Địa chỉ email'],
                ['4', 'password', 'VARCHAR(255)', 'NOT NULL', 'Mật khẩu (BCrypt hash)'],
                ['5', 'first_name', 'VARCHAR(50)', 'NULL', 'Tên'],
                ['6', 'last_name', 'VARCHAR(50)', 'NULL', 'Ho'],
                ['7', 'enabled', 'BOOLEAN', 'DEFAULT true', 'Trạng thái kích hoạt'],
                ['8', 'account_non_expired', 'BOOLEAN', 'DEFAULT true', 'Tài khoản chưa hết hạn'],
                ['9', 'account_non_locked', 'BOOLEAN', 'DEFAULT true', 'Tài khoản chưa bị khóa'],
                ['10', 'credentials_non_expired', 'BOOLEAN', 'DEFAULT true', 'Thông tin xác thực chưa hết hạn'],
                ['11', 'last_login', 'TIMESTAMP', 'NULL', 'Thời gian đăng nhập gần nhất'],
                ['12', 'created_at', 'TIMESTAMP', 'NOT NULL, DEFAULT NOW()', 'Thời gian tạo'],
                ['13', 'updated_at', 'TIMESTAMP', 'NOT NULL, DEFAULT NOW()', 'Thời gian cập nhật'],
            ]
        )

        self.h3('5.2.2. Bảng roles')
        self.table_caption(5, 'Cấu trúc bảng roles')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(100)', 'NOT NULL', 'Tên vai trò (VD: ADMIN, USER)'],
                ['3', 'description', 'VARCHAR(255)', 'NULL', 'Mô tả vai trò'],
                ['4', 'created_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian tạo'],
                ['5', 'updated_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian cập nhật'],
            ]
        )

        self.h3('5.2.3. Bảng permissions')
        self.table_caption(5, 'Cấu trúc bảng permissions')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(100)', 'NOT NULL', 'Tên quyền (VD: READ_PRODUCTS)'],
                ['3', 'resource', 'VARCHAR(100)', 'NULL', 'Tài nguyên (VD: products)'],
                ['4', 'action', 'VARCHAR(100)', 'NULL', 'Hành động (VD: read, write)'],
                ['5', 'description', 'VARCHAR(255)', 'NULL', 'Mô tả quyền'],
            ]
        )

        self.h3('5.2.4. Bảng user_roles')
        self.table_caption(5, 'Cấu trúc bảng user_roles')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'user_id', 'BIGINT', 'PK, FK -> users(id)', 'ID người dùng'],
                ['2', 'role_id', 'BIGINT', 'PK, FK -> roles(id)', 'ID vai trò'],
            ]
        )

        self.h3('5.2.5. Bảng role_permissions')
        self.table_caption(5, 'Cấu trúc bảng role_permissions')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'role_id', 'BIGINT', 'PK, FK -> roles(id)', 'ID vai trò'],
                ['2', 'permission_id', 'BIGINT', 'PK, FK -> permissions(id)', 'ID quyền'],
            ]
        )

        self.h3('5.2.6. Bảng refresh_tokens')
        self.table_caption(5, 'Cấu trúc bảng refresh_tokens')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'token', 'VARCHAR(255)', 'NOT NULL', 'Giá trị refresh token'],
                ['3', 'user_id', 'BIGINT', 'FK -> users(id)', 'ID người dùng sở hữu'],
                ['4', 'expiry_date', 'TIMESTAMP', 'NOT NULL', 'Thời gian hết hạn'],
                ['5', 'created_at', 'TIMESTAMP', 'NOT NULL, DEFAULT NOW()', 'Thời gian tạo'],
            ]
        )

        self.h2('5.3. Category Service Database')

        self.h3('5.3.1. Bảng categories')
        self.table_caption(5, 'Cấu trúc bảng categories')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(100)', 'UNIQUE, NOT NULL', 'Tên danh mục'],
                ['3', 'description', 'VARCHAR(500)', 'NULL', 'Mô tả danh mục'],
                ['4', 'parent_id', 'BIGINT', 'NULL, FK -> categories(id)', 'ID danh mục cha (self-ref)'],
                ['5', 'active', 'BOOLEAN', 'DEFAULT true', 'Trạng thái kích hoạt'],
                ['6', 'sort_order', 'INT', 'DEFAULT 0', 'Thứ tự sắp xếp'],
                ['7', 'created_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian tạo'],
                ['8', 'updated_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian cập nhật'],
                ['9', 'created_by', 'BIGINT', 'NULL', 'ID người tạo'],
                ['10', 'updated_by', 'BIGINT', 'NULL', 'ID người cập nhật'],
            ]
        )

        self.h2('5.4. Product Service Database')

        self.h3('5.4.1. Bảng products (SPU)')
        self.table_caption(5, 'Cấu trúc bảng products')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(200)', 'NOT NULL', 'Tên sản phẩm'],
                ['3', 'slug', 'VARCHAR(200)', 'UNIQUE, NOT NULL', 'URL-friendly identifier'],
                ['4', 'desc', 'VARCHAR(2000)', 'NULL', 'Mô tả sản phẩm'],
                ['5', 'cat_id', 'BIGINT', 'NULL', 'ID danh mục (ref Category Service)'],
                ['6', 'brand', 'VARCHAR(100)', 'NULL', 'Thương hiệu'],
                ['7', 'thumb', 'VARCHAR(500)', 'NULL', 'URL hình ảnh đại diện'],
                ['8', 'images', 'TEXT', 'NULL', 'Danh sách hình ảnh (JSON array)'],
                ['9', 'status', 'VARCHAR(20)', 'DEFAULT ACTIVE', 'Trạng thái: ACTIVE, INACTIVE, DRAFT'],
                ['10', 'created_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian tạo'],
                ['11', 'updated_at', 'TIMESTAMP', 'NULL', 'Thời gian cập nhật'],
                ['12', 'created_by', 'BIGINT', 'NULL', 'ID người tạo'],
                ['13', 'version', 'BIGINT', 'NULL', 'Phiên bản (Optimistic Locking)'],
            ]
        )

        self.h3('5.4.2. Bảng variants (SKU)')
        self.table_caption(5, 'Cấu trúc bảng variants')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'product_id', 'BIGINT', 'FK -> products(id), NOT NULL', 'ID sản phẩm cha'],
                ['3', 'sku', 'VARCHAR(100)', 'UNIQUE, NOT NULL', 'Mã SKU duy nhất'],
                ['4', 'price', 'DECIMAL(10,2)', 'NULL', 'Giá bán'],
                ['5', 'cost', 'DECIMAL(10,2)', 'NULL', 'Giá gốc (vốn)'],
                ['6', 'sale_price', 'DECIMAL(10,2)', 'NULL', 'Giá khuyến mại'],
                ['7', 'qty', 'INT', 'NULL', 'Số lượng tồn kho'],
                ['8', 'img', 'VARCHAR(500)', 'NULL', 'URL hình ảnh biến thể'],
                ['9', 'weight', 'DECIMAL(10,3)', 'NULL', 'Cân nặng (kg)'],
                ['10', 'status', 'VARCHAR(20)', 'DEFAULT ACTIVE', 'Trạng thái'],
                ['11', 'created_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian tạo'],
                ['12', 'updated_at', 'TIMESTAMP', 'NOT NULL', 'Thời gian cập nhật'],
            ]
        )

        self.h3('5.4.3. Bảng attrs')
        self.table_caption(5, 'Cấu trúc bảng attrs')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'name', 'VARCHAR(100)', 'NOT NULL', 'Tên thuộc tính (VD: Màu sắc)'],
                ['3', 'attr_type', 'VARCHAR(50)', 'NULL', 'Loại thuộc tính'],
                ['4', 'description', 'VARCHAR(255)', 'NULL', 'Mô tả'],
            ]
        )

        self.h3('5.4.4. Bảng attr_vals')
        self.table_caption(5, 'Cấu trúc bảng attr_vals')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'id', 'BIGINT', 'PK, AUTO_INCREMENT', 'Khóa chính'],
                ['2', 'attr_id', 'BIGINT', 'FK -> attrs(id), NOT NULL', 'ID thuộc tính cha'],
                ['3', 'val_text', 'VARCHAR(255)', 'NULL', 'Giá trị (VD: Đỏ, Xanh, L, XL)'],
            ]
        )

        self.h3('5.4.5. Bảng variant_attrs')
        self.table_caption(5, 'Cấu trúc bảng variant_attrs')
        self.styled_table(
            ['STT', 'Tên cột', 'Kiểu dữ liệu', 'Ràng buộc', 'Mô tả'],
            [
                ['1', 'variant_id', 'BIGINT', 'PK, FK -> variants(id)', 'ID biến thể'],
                ['2', 'attr_id', 'BIGINT', 'PK, FK -> attrs(id)', 'ID thuộc tính'],
                ['3', 'attr_val_id', 'BIGINT', 'FK -> attr_vals(id)', 'ID giá trị thuộc tính'],
                ['4', 'val_text', 'VARCHAR(255)', 'NULL', 'Giá trị tùy chỉnh'],
            ]
        )

        self.h2('5.5. Quan hệ giữa các bảng')
        self.body('Sơ đồ quan hệ (ERD) giữa các bảng trong hệ thống:')
        self.code(
            'AUTH DATABASE:\n'
            '  users ---< user_roles >--- roles ---< role_permissions >--- permissions\n'
            '  users ---< refresh_tokens\n'
            '\n'
            '  users (1) ---< (N) user_roles (N) >--- (1) roles\n'
            '  roles (1) ---< (N) role_permissions (N) >--- (1) permissions\n'
            '  users (1) ---< (N) refresh_tokens\n'
            '\n'
            'CATEGORY DATABASE:\n'
            '  categories ---< categories (self-referencing: parent_id -> id)\n'
            '\n'
            'PRODUCT DATABASE:\n'
            '  products ---< variants ---< variant_attrs >--- attrs ---< attr_vals\n'
            '\n'
            '  products (1) ---< (N) variants\n'
            '  variants (1) ---< (N) variant_attrs\n'
            '  attrs (1) ---< (N) attr_vals\n'
            '  attrs (1) ---< (N) variant_attrs\n'
            '\n'
            'CROSS-SERVICE (logical, not FK):\n'
            '  products.cat_id --> categories.id (via gRPC call)\n'
            '  categories.created_by --> users.id (via JWT context)\n'
        )
        self.figure_caption(5, 'Sơ đồ quan hệ giữa các bảng (ERD text-based)')

        self.h2('5.6. Chỉ mục (Indexes)')
        self.table_caption(5, 'Danh sách chỉ mục')
        self.styled_table(
            ['STT', 'Bang', 'Chỉ mục', 'Các cột', 'Mục đích'],
            [
                ['1', 'users', 'uk_username', 'username', 'Đảm bảo username duy nhất, tìm kiếm nhanh'],
                ['2', 'users', 'uk_email', 'email', 'Đảm bảo email duy nhất'],
                ['3', 'categories', 'uk_cat_name', 'name', 'Đảm bảo tên danh mục duy nhất'],
                ['4', 'products', 'idx_prod_slug', 'slug', 'Tìm kiếm sản phẩm theo slug'],
                ['5', 'products', 'idx_prod_cat', 'cat_id', 'Lọc sản phẩm theo danh mục'],
                ['6', 'products', 'idx_prod_status', 'status', 'Lọc sản phẩm theo trạng thái'],
                ['7', 'variants', 'uk_sku', 'sku', 'Đảm bảo SKU duy nhất'],
                ['8', 'variants', 'idx_var_product', 'product_id', 'Tìm biến thể theo sản phẩm'],
                ['9', 'refresh_tokens', 'idx_rt_user', 'user_id', 'Tìm token theo user'],
            ]
        )

    # ========== CHAPTER 6: THIET KE API ==========

    def add_chapter_6(self):
        self.h1('CHƯƠNG 6: THIẾT KẾ API')

        self.body('Hệ thống cung cấp RESTful API thông qua API Gateway (port 8080). Tất cả request từ client đều đi qua Gateway, ngoại trừ các endpoint public của Auth Service.')

        self.h2('6.1. Quy ước chung')
        self.bullets([
            'Base URL: http://localhost:8080',
            'Content-Type: application/json',
            'Authentication: Bearer Token (JWT) trong header Authorization',
            'Response format: ApiResponse<T> wrapper voi truong success, message, data',
            'Error format: ErrorResponse voi truong code, status, message, timestamp',
            'Pagination: Tham so page (0-based) va size (default 20)',
        ])

        self.h2('6.2. Auth Service API')
        self.h3('6.2.1. API Công khai (Public)')
        self.table_caption(6, 'Auth Service - API công khai')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Request Body'],
            [
                ['1', 'POST', '/api/auth/register', 'Đăng ký tài khoản', 'username, email, password, firstName, lastName'],
                ['2', 'POST', '/api/auth/login', 'Đăng nhập', 'username, password'],
                ['3', 'POST', '/api/auth/refresh', 'Làm mới token', 'refreshToken'],
                ['4', 'GET', '/api/auth/validate?token=X', 'Xác thực token', '-'],
            ]
        )

        self.h3('6.2.2. API Bảo mật (Protected)')
        self.table_caption(6, 'Auth Service - API bảo mật')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Ghi chú'],
            [
                ['1', 'POST', '/api/auth/logout', 'Đăng xuất', 'Xóa refresh token'],
                ['2', 'GET', '/api/auth/user/{userId}', 'Xem thông tin user', 'Trả về AuthResponseDTO'],
                ['3', 'GET', '/api/auth/check-permission', 'Kiểm tra quyền', 'Params: userId, permission'],
                ['4', 'GET', '/api/auth/check-role', 'Kiểm tra vai trò', 'Params: userId, role'],
            ]
        )

        self.h3('6.2.3. Chi tiết Request/Response')
        self.body('RegisterRequest:', bold=True)
        self.code(
            '{\n'
            '  "username": "john_doe",\n'
            '  "email": "john@example.com",\n'
            '  "password": "password123",\n'
            '  "firstName": "John",\n'
            '  "lastName": "Doe"\n'
            '}'
        )
        self.body('LoginRequest:', bold=True)
        self.code(
            '{\n'
            '  "username": "john_doe",\n'
            '  "password": "password123"\n'
            '}'
        )
        self.body('AuthResponse (Login/Register thành công):', bold=True)
        self.code(
            '{\n'
            '  "success": true,\n'
            '  "message": "Login successful",\n'
            '  "data": {\n'
            '    "accessToken": "eyJhbGciOiJIUzUxMiJ9...",\n'
            '    "refreshToken": "a1b2c3d4-e5f6-...",\n'
            '    "tokenType": "Bearer",\n'
            '    "user": {\n'
            '      "id": 1,\n'
            '      "username": "john_doe",\n'
            '      "email": "john@example.com",\n'
            '      "roles": ["USER"]\n'
            '    }\n'
            '  }\n'
            '}'
        )

        self.h2('6.3. Category Service API')
        self.table_caption(6, 'Category Service - Danh sách API')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Request Body / Params'],
            [
                ['1', 'POST', '/api/categories', 'Tạo danh mục', 'name, description, parentId, sortOrder'],
                ['2', 'PUT', '/api/categories/{id}', 'Cập nhật danh mục', 'name, description, parentId, sortOrder'],
                ['3', 'GET', '/api/categories/{id}', 'Chi tiết danh mục', '-'],
                ['4', 'GET', '/api/categories', 'Danh sách danh mục', 'Param: activeOnly (boolean)'],
                ['5', 'GET', '/api/categories/children', 'Danh mục con', 'Param: parentId'],
                ['6', 'DELETE', '/api/categories/{id}', 'Xóa danh mục', '-'],
                ['7', 'PATCH', '/api/categories/{id}/activate', 'Kích hoạt', '-'],
                ['8', 'PATCH', '/api/categories/{id}/deactivate', 'Vô hiệu hóa', '-'],
            ]
        )

        self.h2('6.4. Product Service API')
        self.h3('6.4.1. Product API')
        self.table_caption(6, 'Product API endpoints')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Ghi chú'],
            [
                ['1', 'POST', '/api/products', 'Tạo sản phẩm', 'CreateProductRequest'],
                ['2', 'PUT', '/api/products/{id}', 'Cập nhật sản phẩm', 'UpdateProductRequest'],
                ['3', 'GET', '/api/products/{id}', 'Chi tiết sản phẩm', 'Kèm danh sách variants'],
                ['4', 'GET', '/api/products/slug/{slug}', 'Tìm theo slug', 'URL-friendly'],
                ['5', 'GET', '/api/products', 'Danh sách (phân trang)', 'Params: page, size'],
                ['6', 'GET', '/api/products/cat/{catId}', 'Theo danh mục', '-'],
                ['7', 'GET', '/api/products/search?q=X', 'Tìm kiếm', 'Theo từ khóa'],
                ['8', 'POST', '/api/products/batch', 'Lấy nhiều SP', 'Body: list of IDs'],
                ['9', 'DELETE', '/api/products/{id}', 'Xóa sản phẩm', '-'],
            ]
        )

        self.h3('6.4.2. Variant API')
        self.table_caption(6, 'Variant API endpoints')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Ghi chú'],
            [
                ['1', 'POST', '/api/variants', 'Tạo biến thể', 'sku, price, cost, salePrice, qty, weight'],
                ['2', 'PUT', '/api/variants/{id}', 'Cập nhật biến thể', '-'],
                ['3', 'GET', '/api/variants/{id}', 'Chi tiết biến thể', '-'],
                ['4', 'GET', '/api/variants/product/{productId}', 'Theo sản phẩm', '-'],
                ['5', 'PATCH', '/api/variants/{id}/stock', 'Cập nhật tồn kho', 'Body: quantity, operation'],
                ['6', 'DELETE', '/api/variants/{id}', 'Xóa biến thể', '-'],
            ]
        )

        self.h3('6.4.3. Attribute API')
        self.table_caption(6, 'Attribute API endpoints')
        self.styled_table(
            ['STT', 'Method', 'Endpoint', 'Mô tả', 'Ghi chú'],
            [
                ['1', 'POST', '/api/attrs', 'Tạo thuộc tính', 'name, attrType, description'],
                ['2', 'POST', '/api/attrs/{id}/values', 'Thêm giá trị', 'valText'],
                ['3', 'GET', '/api/attrs', 'Danh sách thuộc tính', '-'],
                ['4', 'GET', '/api/attrs/{id}', 'Chi tiết thuộc tính', 'Kèm attr_vals'],
                ['5', 'DELETE', '/api/attrs/{id}', 'Xóa thuộc tính', 'Cascade xóa attr_vals'],
            ]
        )

    # ========== CHAPTER 7: LUONG XU LY ==========

    def add_chapter_7(self):
        self.h1('CHƯƠNG 7: LUỒNG XỬ LÝ')

        self.h2('7.1. Luồng đăng ký tài khoản')
        self.code(
            'Client              API Gateway          Auth Service           Database\n'
            '  |                      |                     |                    |\n'
            '  |--- POST /register -->|                     |                    |\n'
            '  |                      |--- Forward -------->|                    |\n'
            '  |                      |                     |--- Check username->|\n'
            '  |                      |                     |<-- OK/Exists ------|  \n'
            '  |                      |                     |--- Check email --->|\n'
            '  |                      |                     |<-- OK/Exists ------|  \n'
            '  |                      |                     |--- BCrypt hash     |\n'
            '  |                      |                     |--- Save user ----->|\n'
            '  |                      |                     |<-- User saved -----|  \n'
            '  |                      |                     |--- Assign role --->|\n'
            '  |                      |                     |--- Gen JWT token   |\n'
            '  |                      |                     |--- Save refresh -->|\n'
            '  |                      |<-- AuthResponse ----|                    |\n'
            '  |<-- 200 + tokens -----|                     |                    |\n'
        )
        self.figure_caption(7, 'Sequence diagram - Luồng đăng ký tài khoản')

        self.h2('7.2. Luồng đăng nhập')
        self.code(
            'Client              API Gateway          Auth Service           Database\n'
            '  |                      |                     |                    |\n'
            '  |--- POST /login ----->|                     |                    |\n'
            '  |                      |--- Forward -------->|                    |\n'
            '  |                      |                     |--- Find user ----->|\n'
            '  |                      |                     |<-- User data ------|  \n'
            '  |                      |                     |--- Verify BCrypt   |\n'
            '  |                      |                     |--- Gen access JWT  |\n'
            '  |                      |                     |--- Gen refresh tok |\n'
            '  |                      |                     |--- Save refresh -->|\n'
            '  |                      |                     |--- Update login -->|\n'
            '  |                      |<-- AuthResponse ----|                    |\n'
            '  |<-- 200 + tokens -----|                     |                    |\n'
        )
        self.figure_caption(7, 'Sequence diagram - Luồng đăng nhập')

        self.h2('7.3. Luồng xử lý request qua Gateway')
        self.code(
            'Client              API Gateway          JWT Filter        Backend Service\n'
            '  |                      |                     |                    |\n'
            '  |--- GET /api/xxx ---->|                     |                    |\n'
            '  |  (Bearer token)      |--- Check route ---->|                    |\n'
            '  |                      |                     |--- Extract token   |\n'
            '  |                      |                     |--- Validate sign   |\n'
            '  |                      |                     |--- Check expiry    |\n'
            '  |                      |                     |--- Extract claims  |\n'
            '  |                      |<-- Add headers -----|                    |\n'
            '  |                      |  (X-User-Id,        |                    |\n'
            '  |                      |   X-User-Name)      |                    |\n'
            '  |                      |--- Forward -------->|--- Process ------->|\n'
            '  |                      |<-- Response --------|<-- Data -----------|\n'
            '  |<-- 200 + data -------|                     |                    |\n'
        )
        self.figure_caption(7, 'Sequence diagram - Luồng xử lý request qua Gateway (protected route)')

        self.h2('7.4. Luồng tạo sản phẩm')
        self.code(
            'Client       Gateway      Product Service    Category Svc (gRPC)   Database\n'
            '  |              |               |                    |                 |\n'
            '  |-- POST /products -->|        |                    |                 |\n'
            '  |              |-- JWT check ->|                    |                 |\n'
            '  |              |-- Forward --->|                    |                 |\n'
            '  |              |               |-- Gen slug         |                 |\n'
            '  |              |               |-- Check slug ----->|                 |\n'
            '  |              |               |<- OK/Conflict -----|                 |\n'
            '  |              |               |-- Validate catId --|                 |\n'
            '  |              |               |   (gRPC call) ---->|                 |\n'
            '  |              |               |<- Category OK -----|                 |\n'
            '  |              |               |-- Save product ---------------------->|\n'
            '  |              |               |<- Product saved -----------------------|\n'
            '  |              |               |-- Publish Event    |                 |\n'
            '  |              |               |   (ProductCreated) |                 |\n'
            '  |              |<- ProductDTO -|                    |                 |\n'
            '  |<- 201 Created|               |                    |                 |\n'
        )
        self.figure_caption(7, 'Sequence diagram - Luồng tạo sản phẩm (với gRPC validation)')

        self.h2('7.5. Luồng làm mới token')
        self.code(
            'Client              API Gateway          Auth Service           Database\n'
            '  |                      |                     |                    |\n'
            '  |--- POST /refresh --->|                     |                    |\n'
            '  |  (refreshToken)      |--- Forward -------->|                    |\n'
            '  |                      |                     |--- Find token ---->|\n'
            '  |                      |                     |<-- Token data -----|  \n'
            '  |                      |                     |--- Check expiry    |\n'
            '  |                      |                     |--- Gen new JWT     |\n'
            '  |                      |<-- New accessToken -|                    |\n'
            '  |<-- 200 + new token --|                     |                    |\n'
        )
        self.figure_caption(7, 'Sequence diagram - Luồng làm mới token')

    # ========== CHAPTER 8: GIAO TIEP GIUA CAC SERVICE ==========

    def add_chapter_8(self):
        self.h1('CHƯƠNG 8: GIAO TIẾP GIỮA CÁC SERVICE')

        self.h2('8.1. Tổng quan')
        self.body('Hệ thống sử dụng hai phương thức giao tiếp giữa các service:')
        self.numbers([
            'REST API (đồng bộ): Giao tiếp từ client đến service thông qua API Gateway.',
            'gRPC (đồng bộ, hiệu năng cao): Giao tiếp trực tiếp giữa các service nội bộ.',
        ])
        self.body('gRPC được sử dụng cho các cuộc gọi nội bộ giữa services vì có hiệu năng cao hơn REST (binary protocol, HTTP/2, streaming). REST được sử dụng cho giao tiếp với client bên ngoài.')

        self.h2('8.2. Ma trận giao tiếp')
        self.table_caption(8, 'Ma trận giao tiếp giữa các service')
        self.styled_table(
            ['Từ Service', 'Đến Service', 'Giao thức', 'Mục đích', 'Port'],
            [
                ['Client', 'API Gateway', 'REST/HTTP', 'Mọi request từ client', '8080'],
                ['API Gateway', 'Auth Service', 'REST/HTTP', 'Định tuyến auth requests', '8081'],
                ['API Gateway', 'Category Service', 'REST/HTTP', 'Định tuyến category requests', '8082'],
                ['API Gateway', 'Product Service', 'REST/HTTP', 'Định tuyến product requests', '8083'],
                ['Product Service', 'Category Service', 'gRPC', 'Xác thực catId khi tạo sản phẩm', '9082'],
                ['Any Service', 'Auth Service', 'gRPC', 'Xác thực token, lấy user info', '9091'],
                ['All Services', 'Eureka Server', 'REST/HTTP', 'Đăng ký và phát hiện service', '8761'],
            ]
        )

        self.h2('8.3. gRPC Service Definitions')

        self.h3('8.3.1. Auth gRPC Service')
        self.body('Auth Service cung cấp gRPC service trên port 9091 với các method:')
        self.table_caption(8, 'Auth gRPC methods')
        self.styled_table(
            ['STT', 'Method', 'Request', 'Response', 'Mô tả'],
            [
                ['1', 'ValidateToken', 'ValidateTokenRequest (token)', 'ValidateTokenResponse (valid, userId, username)', 'Xác thực JWT token'],
                ['2', 'GetUserById', 'GetUserByIdRequest (userId)', 'UserResponse (id, username, email, roles)', 'Lấy thông tin user'],
                ['3', 'GetUserByUsername', 'GetUserByUsernameRequest (username)', 'UserResponse', 'Lấy user theo username'],
                ['4', 'CheckPermission', 'CheckPermissionRequest (userId, permission)', 'CheckPermissionResponse (hasPermission)', 'Kiểm tra quyền'],
                ['5', 'CheckRole', 'CheckRoleRequest (userId, role)', 'CheckRoleResponse (hasRole)', 'Kiểm tra vai trò'],
            ]
        )

        self.h3('8.3.2. Category gRPC Service')
        self.body('Category Service cung cấp gRPC service trên port 9082 để các service khác (như Product Service) có thể truy vấn thông tin danh mục.')

        self.h3('8.3.3. Proto Definitions')
        self.body('Các file .proto được định nghĩa trong common-lib và được chia sẻ giữa các service:')
        self.bullets([
            'auth.proto: Định nghĩa AuthService với các RPC methods cho xác thực.',
            'user.proto: Định nghĩa message User, Role, Permission cho giao tiếp.',
            'product.proto: Định nghĩa message Product, Variant cho giao tiếp.',
        ])

        self.h2('8.4. Dự kiến: Message Queue (Kafka)')
        self.body('Trong tương lai, hệ thống sẽ tích hợp Apache Kafka để xử lý giao tiếp bất đồng bộ giữa các service:')
        self.table_caption(8, 'Các Kafka topic dự kiến')
        self.styled_table(
            ['STT', 'Topic', 'Producer', 'Consumer', 'Mục đích'],
            [
                ['1', 'product-created', 'Product Service', 'Inventory, Search', 'Thông báo sản phẩm mới được tạo'],
                ['2', 'product-updated', 'Product Service', 'Search, Cache', 'Cập nhật thông tin sản phẩm'],
                ['3', 'order-placed', 'Order Service', 'Inventory, Notification', 'Thông báo đơn hàng mới'],
                ['4', 'stock-updated', 'Inventory Service', 'Product, Notification', 'Cập nhật tồn kho'],
                ['5', 'user-registered', 'Auth Service', 'Notification', 'Thông báo đăng ký mới'],
            ]
        )

    # ========== CHAPTER 9: BAO MAT ==========

    def add_chapter_9(self):
        self.h1('CHƯƠNG 9: BẢO MẬT')

        self.h2('9.1. Tổng quan bảo mật')
        self.body('Hệ thống áp dụng mô hình bảo mật nhiều lớp (defense in depth) với các thành phần chính:')
        self.numbers([
            'API Gateway: Điểm vào duy nhất, JWT validation, CORS, rate limiting.',
            'JWT Authentication: Token-based authentication không trạng thái (stateless).',
            'RBAC (Role-Based Access Control): Phân quyền dựa trên vai trò và quyền.',
            'BCrypt Password Hashing: Mã hóa mật khẩu một chiều.',
            'Circuit Breaker: Bảo vệ hệ thống khỏi lỗi liên hoàn (cascading failures).',
        ])

        self.h2('9.2. JWT (JSON Web Token)')
        self.table_caption(9, 'Cấu hình JWT')
        self.styled_table(
            ['Thuộc tính', 'Giá trị', 'Mô tả'],
            [
                ['Algorithm', 'HMAC-SHA-512 (HS512)', 'Thuật toán ký token'],
                ['Access Token TTL', '3,600,000 ms (1 gio)', 'Thời gian sống access token'],
                ['Refresh Token TTL', '604,800,000 ms (7 ngay)', 'Thời gian sống refresh token'],
                ['Header format', 'Authorization: Bearer {token}', 'Định dạng gửi token'],
                ['Token storage', 'Client-side (access), DB (refresh)', 'Nơi lưu token'],
            ]
        )

        self.body('Cấu trúc JWT payload:', bold=True)
        self.code(
            '{\n'
            '  "sub": "john_doe",        // Subject (username)\n'
            '  "userId": 1,              // User ID\n'
            '  "roles": ["ADMIN"],       // Danh sach vai tro\n'
            '  "iat": 1707580800,        // Issued at\n'
            '  "exp": 1707584400         // Expiration (iat + 3600s)\n'
            '}'
        )

        self.h2('9.3. RBAC (Role-Based Access Control)')
        self.body('Mô hình phân quyền:')
        self.code(
            'User (1) ---< (N) UserRole (N) >--- (1) Role\n'
            'Role (1) ---< (N) RolePermission (N) >--- (1) Permission\n'
            '\n'
            'Vi du:\n'
            '  User "admin" --> Role "ADMIN" --> Permissions: [READ_*, WRITE_*, DELETE_*]\n'
            '  User "john"  --> Role "USER"  --> Permissions: [READ_PRODUCTS, READ_CATEGORIES]\n'
        )
        self.figure_caption(9, 'Mô hình RBAC')

        self.h2('9.4. Gateway Security Filter')
        self.body('JwtAuthenticationFilter trong API Gateway thực hiện:')
        self.numbers([
            'Nhận request từ client với Authorization: Bearer {token}.',
            'Kiểm tra route có yêu cầu xác thực hay không (public vs protected).',
            'Giải mã và xác thực JWT (kiểm tra chữ ký, thời gian hết hạn).',
            'Trích xuất claims (userId, username, roles) từ token.',
            'Thêm các header nội bộ: X-User-Id, X-User-Name.',
            'Chuyển tiếp request đến backend service tương ứng.',
        ])

        self.body('Các route công khai (không yêu cầu JWT):', bold=True)
        self.bullets([
            'POST /api/auth/register',
            'POST /api/auth/login',
            'POST /api/auth/refresh',
            'GET /api/auth/validate',
        ])

        self.h2('9.5. Circuit Breaker')
        self.table_caption(9, 'Cấu hình Circuit Breaker (Resilience4J)')
        self.styled_table(
            ['Thuộc tính', 'Giá trị', 'Mô tả'],
            [
                ['Failure rate threshold', '50%', 'Mở circuit khi tỷ lệ lỗi >= 50%'],
                ['Wait duration (open)', '5 giay', 'Thời gian chờ trước khi thử lại'],
                ['Sliding window size', '10', 'Số lượng request trong cửa sổ trượt'],
                ['Permitted calls (half-open)', '3', 'Số request thử nghiệm khi half-open'],
                ['Fallback', 'FallbackController', 'Trả về response mặc định khi circuit mở'],
            ]
        )

        self.h2('9.6. Các biện pháp bảo mật khác')
        self.bullets([
            'CORS Configuration: Cấu hình cho phép origin, method, headers cụ thể.',
            'Input Validation: Sử dụng @Valid, @NotBlank, @Size để validate request.',
            'Global Exception Handler: Xử lý lỗi tập trung, không lộ thông tin nhạy cảm.',
            'HTTPS: Dự kiến bắt buộc HTTPS trong môi trường production.',
            'Rate Limiting: Cấu hình Redis-based rate limiting (dự kiến).',
            'Password Policy: Tối thiểu 6 ký tự, lưu trữ bằng BCrypt hash.',
        ])

    # ========== CHAPTER 10: TRIEN KHAI ==========

    def add_chapter_10(self):
        self.h1('CHƯƠNG 10: TRIỂN KHAI')

        self.h2('10.1. Docker Compose')
        self.body('Hệ thống sử dụng Docker Compose để quản lý các infrastructure services:')
        self.table_caption(10, 'Docker Compose services')
        self.styled_table(
            ['STT', 'Service', 'Image', 'Port', 'Volume', 'Mục đích'],
            [
                ['1', 'auth-db', 'postgres:15', '5432:5432', 'auth-db-data', 'Database Auth Service'],
                ['2', 'product-db', 'postgres:15', '5434:5432', 'product-db-data', 'Database Product Service'],
                ['3', 'category-db', 'postgres:15', '5435:5432', 'category-db-data', 'Database Category Service'],
                ['4', 'redis', 'redis:7', '6379:6379', 'redis-data', 'Cache, rate limiting'],
                ['5', 'pgadmin', 'dpage/pgadmin4', '5050:80', 'pgadmin-data', 'Database management UI'],
            ]
        )

        self.h2('10.2. Biến môi trường')
        self.table_caption(10, 'Biến môi trường chính')
        self.styled_table(
            ['Biến', 'Giá trị mặc định', 'Mô tả'],
            [
                ['POSTGRES_USER', 'admin', 'Database username'],
                ['POSTGRES_PASSWORD', 'admin123', 'Database password'],
                ['POSTGRES_DB', '{service}_db', 'Ten database'],
                ['PGADMIN_EMAIL', 'admin@admin.com', 'PgAdmin login email'],
                ['PGADMIN_PASSWORD', 'admin', 'PgAdmin login password'],
                ['JWT_SECRET', '(256-bit key)', 'JWT signing secret'],
                ['JWT_ACCESS_EXPIRY', '3600000', 'Access token TTL (ms)'],
                ['JWT_REFRESH_EXPIRY', '604800000', 'Refresh token TTL (ms)'],
            ]
        )

        self.h2('10.3. Các lệnh khởi động')
        self.body('Hệ thống cung cấp các script tiện ích:')
        self.table_caption(10, 'Các lệnh khởi động hệ thống')
        self.styled_table(
            ['Lệnh', 'Mô tả'],
            [
                ['./start.sh all', 'Build và khởi động toàn bộ hệ thống'],
                ['./start.sh db', 'Chỉ khởi động Docker containers (databases, redis)'],
                ['./start.sh auth', 'Khởi động Auth Service'],
                ['./start.sh category', 'Khởi động Category Service'],
                ['./start.sh product', 'Khởi động Product Service'],
                ['./start.sh gateway', 'Khởi động API Gateway'],
                ['./start.sh eureka', 'Khởi động Eureka Server'],
                ['./start.sh stop', 'Dừng tất cả services'],
                ['./start.sh clean', 'Dừng và xóa Docker volumes'],
                ['./dev.sh', 'Khởi động nhanh cho môi trường dev'],
                ['./test-api.sh all', 'Chạy tất cả API tests'],
            ]
        )

        self.h2('10.4. Dự kiến: Kubernetes (K8s)')
        self.body('Trong giai đoạn tiếp theo, hệ thống sẽ được triển khai trên Kubernetes:')
        self.bullets([
            'Mỗi service sẽ có Deployment riêng với replica count có thể scale.',
            'Sử dụng Service (ClusterIP) cho giao tiếp nội bộ giữa các pod.',
            'Ingress Controller thay thế API Gateway cho routing bên ngoài.',
            'ConfigMap và Secret cho quản lý cấu hình và thông tin nhạy cảm.',
            'Horizontal Pod Autoscaler (HPA) tự động scale dựa trên CPU/memory.',
            'Persistent Volume Claims (PVC) cho database storage.',
            'Helm Charts để quản lý deployment templates.',
        ])

        self.h2('10.5. Dự kiến: CI/CD Pipeline')
        self.body('Dự kiến triển khai CI/CD với GitHub Actions:')
        self.numbers([
            'Code Push: Developer push code lên GitHub repository.',
            'Build: Maven build, run unit tests, tạo Docker image.',
            'Test: Chạy integration tests trên môi trường staging.',
            'Security Scan: Quét lỗ hổng bảo mật (dependency check, SAST).',
            'Deploy Staging: Tự động deploy lên môi trường staging (K8s).',
            'Approval: Manual approval để deploy lên production.',
            'Deploy Production: Rolling update trên K8s production cluster.',
            'Monitor: Theo dõi metrics, logs, alerts sau khi deploy.',
        ])

    # ========== CHAPTER 11: CONG NGHE DU KIEN BO SUNG ==========

    def add_chapter_11(self):
        self.h1('CHƯƠNG 11: CÔNG NGHỆ DỰ KIẾN BỔ SUNG')

        self.h2('11.1. AI Gợi ý Sản phẩm (Python)')
        self.body('Hệ thống dự kiến tích hợp module gợi ý sản phẩm (Recommendation Engine) sử dụng Python và Machine Learning:')
        self.table_caption(11, 'Thông tin module AI Recommendation')
        self.styled_table(
            ['Thuộc tính', 'Chi tiết'],
            [
                ['Ngôn ngữ', 'Python 3.11+'],
                ['Framework', 'FastAPI / Flask'],
                ['ML Libraries', 'scikit-learn, TensorFlow / PyTorch'],
                ['Thuật toán', 'Collaborative Filtering, Content-Based Filtering'],
                ['Giao tiếp', 'REST API hoặc gRPC với Product Service và Order Service'],
                ['Data Pipeline', 'Thu thập dữ liệu từ user behavior, order history, product views'],
            ]
        )
        self.body('Các chức năng dự kiến:')
        self.bullets([
            'Gợi ý sản phẩm dựa trên lịch sử mua hàng của user (Collaborative Filtering).',
            'Gợi ý sản phẩm tương tự dựa trên thuộc tính sản phẩm (Content-Based).',
            'Gợi ý sản phẩm phổ biến (Trending, Best Sellers).',
            'Cá nhân hóa trang chủ cho từng user.',
        ])

        self.h2('11.2. Apache Kafka')
        self.body('Kafka được sử dụng làm message broker cho giao tiếp bất đồng bộ giữa các microservices:')
        self.bullets([
            'Event-Driven Architecture: Mỗi service publish events khi có thay đổi dữ liệu.',
            'Decoupling: Services không cần biết về nhau, chỉ cần subscribe topic.',
            'Reliability: Message được lưu trữ bền vững (persistent), đảm bảo không mất dữ liệu.',
            'Scalability: Kafka hỗ trợ partition và consumer group để xử lý song song.',
        ])
        self.body('Các use case chính:')
        self.numbers([
            'Product Service publish ProductCreatedEvent -> Inventory Service tạo bản ghi tồn kho.',
            'Order Service publish OrderPlacedEvent -> Inventory Service giảm tồn kho.',
            'Auth Service publish UserRegisteredEvent -> Notification Service gửi email chào mừng.',
            'Product Service publish ProductUpdatedEvent -> Search Service cập nhật index Elasticsearch.',
        ])

        self.h2('11.3. Redis')
        self.body('Redis được sử dụng cho nhiều mục đích trong hệ thống:')
        self.table_caption(11, 'Các use case của Redis')
        self.styled_table(
            ['STT', 'Use Case', 'Mô tả', 'Data Structure'],
            [
                ['1', 'API Response Cache', 'Cache kết quả truy vấn sản phẩm, danh mục', 'String (JSON)'],
                ['2', 'Session Store', 'Lưu trữ session của user (nếu cần)', 'Hash'],
                ['3', 'Rate Limiting', 'Giới hạn số request mỗi giây từ một IP/user', 'String (counter)'],
                ['4', 'Cart Storage', 'Lưu giỏ hàng tạm thời của user', 'Hash'],
                ['5', 'Distributed Lock', 'Khóa phân tán cho các thao tác đồng thời', 'String (SET NX)'],
                ['6', 'Pub/Sub', 'Thông báo real-time (ngoài Kafka)', 'Pub/Sub channels'],
            ]
        )

        self.h2('11.4. Elasticsearch')
        self.body('Elasticsearch được sử dụng cho chức năng tìm kiếm sản phẩm nâng cao:')
        self.bullets([
            'Full-text search: Tìm kiếm sản phẩm theo tên, mô tả, thương hiệu.',
            'Fuzzy matching: Tìm kiếm gần đúng, hỗ trợ lỗi chính tả.',
            'Autocomplete: Gợi ý từ khóa khi người dùng gõ tìm kiếm.',
            'Faceted search: Lọc theo danh mục, giá, thương hiệu, thuộc tính.',
            'Aggregation: Thống kê số lượng sản phẩm theo danh mục, khoảng giá.',
        ])
        self.body('Dữ liệu sản phẩm từ Product Service sẽ được đồng bộ sang Elasticsearch qua Kafka events (ProductCreated, ProductUpdated, ProductDeleted).')

        self.h2('11.5. Tổng hợp lộ trình phát triển')
        self.table_caption(11, 'Lộ trình phát triển dự án')
        self.styled_table(
            ['Giai đoạn', 'Nội dung', 'Công nghệ', 'Trạng thái'],
            [
                ['Phase 1', 'Core Services (Auth, Category, Product, Gateway)', 'Spring Boot, JWT, gRPC, H2', 'Hoàn thành'],
                ['Phase 2', 'Infrastructure (Docker, PostgreSQL, Redis)', 'Docker Compose, PostgreSQL 15, Redis 7', 'Đang triển khai'],
                ['Phase 3', 'Business Services (Inventory, Cart, Order)', 'Spring Boot, Kafka', 'Dự kiến'],
                ['Phase 4', 'Search & AI (Elasticsearch, Recommendation)', 'Elasticsearch, Python, FastAPI', 'Dự kiến'],
                ['Phase 5', 'DevOps (K8s, CI/CD, Monitoring)', 'Kubernetes, GitHub Actions, Prometheus', 'Dự kiến'],
            ]
        )

    # ========== APPENDIX ==========

    def add_appendix(self):
        self.h1('PHỤ LỤC')

        self.h2('A. Danh sách URL truy cập')
        self.table_caption('A', 'Danh sách URL truy cập các thành phần')
        self.styled_table(
            ['STT', 'Thành phần', 'URL', 'Ghi chú'],
            [
                ['1', 'API Gateway Swagger', 'http://localhost:8080/swagger-ui.html', 'API documentation'],
                ['2', 'Auth Service Swagger', 'http://localhost:8081/swagger-ui.html', 'Auth API docs'],
                ['3', 'Category Service Swagger', 'http://localhost:8082/swagger-ui.html', 'Category API docs'],
                ['4', 'Product Service Swagger', 'http://localhost:8083/swagger-ui.html', 'Product API docs'],
                ['5', 'Eureka Dashboard', 'http://localhost:8761', 'admin/admin123'],
                ['6', 'PgAdmin', 'http://localhost:5050', 'admin@admin.com/admin'],
                ['7', 'H2 Console (Auth)', 'http://localhost:8081/h2-console', 'Dev only'],
            ]
        )

        self.h2('B. Cấu hình mẫu (Configuration Samples)')
        self.body('B.1. Docker Compose (docker-compose.yml):', bold=True)
        self.code(
            'version: "3.8"\n'
            'services:\n'
            '  auth-db:\n'
            '    image: postgres:15\n'
            '    ports: ["5432:5432"]\n'
            '    environment:\n'
            '      POSTGRES_DB: auth_db\n'
            '      POSTGRES_USER: admin\n'
            '      POSTGRES_PASSWORD: admin123\n'
            '  product-db:\n'
            '    image: postgres:15\n'
            '    ports: ["5434:5432"]\n'
            '  category-db:\n'
            '    image: postgres:15\n'
            '    ports: ["5435:5432"]\n'
            '  redis:\n'
            '    image: redis:7\n'
            '    ports: ["6379:6379"]'
        )
        self.body('B.2. API Gateway Route Config (application.yml):', bold=True)
        self.code(
            'spring:\n'
            '  cloud:\n'
            '    gateway:\n'
            '      routes:\n'
            '        - id: auth-public\n'
            '          uri: http://localhost:8081\n'
            '          predicates:\n'
            '            - Path=/api/auth/register,/api/auth/login,/api/auth/refresh\n'
            '        - id: auth-protected\n'
            '          uri: http://localhost:8081\n'
            '          predicates:\n'
            '            - Path=/api/auth/user/**,/api/auth/check-**\n'
            '          filters:\n'
            '            - JwtAuthenticationFilter\n'
            '        - id: category-service\n'
            '          uri: http://localhost:8082\n'
            '          predicates:\n'
            '            - Path=/api/categories/**\n'
            '          filters:\n'
            '            - JwtAuthenticationFilter'
        )
        self.body('B.3. JWT Configuration:', bold=True)
        self.code(
            'jwt:\n'
            '  secret: mySecretKeyForJWT...AtLeast256Bits\n'
            '  access-token-expiration: 3600000   # 1 hour\n'
            '  refresh-token-expiration: 604800000 # 7 days'
        )
        self.body('B.4. gRPC Client Config (Product Service -> Category Service):', bold=True)
        self.code(
            'grpc:\n'
            '  client:\n'
            '    category-service:\n'
            '      address: static://localhost:9082\n'
            '      negotiationType: plaintext\n'
            '      keepAliveTime: 30s\n'
            '      keepAliveTimeout: 5s'
        )

    # ========== MAIN ==========

    def generate(self):
        print("Dang tao tai lieu dac ta...")
        self.add_cover_page()
        self.add_toc()
        self.add_page_number()

        print("  Lich su phien ban...")
        self.add_version_history()
        print("  Bang chu thich tu ngu...")
        self.add_glossary()

        print("  Chuong 1: Tong quan du an...")
        self.add_chapter_1()
        print("  Chuong 2: Kiến trúc hệ thống...")
        self.add_chapter_2()
        print("  Chuong 3: Dac ta yeu cau...")
        self.add_chapter_3()
        print("  Chuong 4: Use Case...")
        self.add_chapter_4()
        print("  Chuong 5: Thiet ke CSDL...")
        self.add_chapter_5()
        print("  Chuong 6: Thiet ke API...")
        self.add_chapter_6()
        print("  Chuong 7: Luong xu ly...")
        self.add_chapter_7()
        print("  Chuong 8: Giao tiep giua cac service...")
        self.add_chapter_8()
        print("  Chuong 9: Bao mat...")
        self.add_chapter_9()
        print("  Chuong 10: Trien khai...")
        self.add_chapter_10()
        print("  Chuong 11: Cong nghe du kien...")
        self.add_chapter_11()
        print("  Phu luc...")
        self.add_appendix()

        output_path = os.path.join(os.path.dirname(__file__), 'DacTa_MicroservicesPlatform.docx')
        self.doc.save(output_path)
        print(f"\nHoan thanh! File duoc luu tai: {output_path}")
        return output_path


if __name__ == '__main__':
    gen = SpecDocumentGenerator()
    gen.generate()
