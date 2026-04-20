#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Generator for detailed Domain Model documentation of Auth Service.
Bilingual (Vietnamese with diacritics + English).
Describes each Aggregate/Entity and its Value Objects in detail.
"""

from docx import Document
from docx.shared import Pt, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.oxml.ns import qn
from docx.oxml import OxmlElement
from datetime import datetime
import os


class DomainModelDocGenerator:
    def __init__(self):
        self.doc = Document()
        self.table_counters = {}
        self._setup_page()
        self._setup_styles()

    def _setup_page(self):
        s = self.doc.sections[0]
        s.page_height = Cm(29.7)
        s.page_width = Cm(21.0)
        s.top_margin = Cm(2.5)
        s.bottom_margin = Cm(2.5)
        s.left_margin = Cm(3.0)
        s.right_margin = Cm(2.0)

    def _setup_styles(self):
        styles = self.doc.styles
        for name, size in [('Heading 1', 16), ('Heading 2', 14), ('Heading 3', 12)]:
            s = styles[name]
            s.font.name = 'Times New Roman'
            s.font.size = Pt(size)
            s.font.bold = True
            s.font.color.rgb = RGBColor(0, 0, 0)
            s.paragraph_format.space_before = Pt(12 if size == 16 else 8)
            s.paragraph_format.space_after = Pt(6)
            if size == 16:
                s.paragraph_format.page_break_before = True
        n = styles['Normal']
        n.font.name = 'Times New Roman'
        n.font.size = Pt(12)
        n.paragraph_format.line_spacing_rule = WD_LINE_SPACING.ONE_POINT_FIVE
        n.paragraph_format.space_after = Pt(6)

    def _shd(self, element, color):
        shd = OxmlElement('w:shd')
        shd.set(qn('w:fill'), color)
        shd.set(qn('w:val'), 'clear')
        element.get_or_add_tcPr().append(shd)

    def caption(self, ch, text):
        if ch not in self.table_counters:
            self.table_counters[ch] = 0
        self.table_counters[ch] += 1
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f"Bảng {ch}.{self.table_counters[ch]}: {text}")
        r.font.name = 'Times New Roman'
        r.font.size = Pt(11)
        r.font.italic = True

    def styled_table(self, headers, rows):
        t = self.doc.add_table(rows=1 + len(rows), cols=len(headers))
        t.style = 'Table Grid'
        for i, h in enumerate(headers):
            c = t.rows[0].cells[i]
            c.text = h
            c.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
            r = c.paragraphs[0].runs[0]
            r.font.name = 'Times New Roman'
            r.font.size = Pt(10)
            r.font.bold = True
            r.font.color.rgb = RGBColor(255, 255, 255)
            self._shd(c._element, '1F3864')
        for ri, rd in enumerate(rows):
            for ci, cd in enumerate(rd):
                c = t.rows[ri + 1].cells[ci]
                c.text = str(cd)
                r = c.paragraphs[0].runs[0]
                r.font.name = 'Times New Roman'
                r.font.size = Pt(10)
                if ri % 2 == 1:
                    self._shd(c._element, 'F2F2F2')
        return t

    def p(self, text, bold=False, italic=False):
        p = self.doc.add_paragraph()
        r = p.add_run(text)
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.bold = bold
        r.italic = italic
        return p

    def bullets(self, items):
        for item in items:
            p = self.doc.add_paragraph(style='List Bullet')
            r = p.add_run(item)
            r.font.name = 'Times New Roman'
            r.font.size = Pt(11)

    def code(self, text):
        p = self.doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(0.8)
        r = p.add_run(text)
        r.font.name = 'Consolas'
        r.font.size = Pt(9)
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

    # ========== COVER ==========
    def add_cover(self):
        for _ in range(3):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('TÀI LIỆU MÔ HÌNH MIỀN')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(16)
        r.bold = True
        self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('DOMAIN MODEL SPECIFICATION\nAuth Service — Aggregates, Entities, Value Objects')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(18)
        r.bold = True
        r.font.color.rgb = RGBColor(31, 56, 100)
        for _ in range(4):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run('Song ngữ: Tiếng Việt + English\nPhiên bản: 1.0')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        for _ in range(3):
            self.doc.add_paragraph()
        p = self.doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        r = p.add_run(f'Ngày tạo / Created: {datetime.now().strftime("%d/%m/%Y")}')
        r.font.name = 'Times New Roman'
        r.font.size = Pt(12)
        r.italic = True
        self.doc.add_page_break()

    # ========== INTRO ==========
    def add_intro(self):
        self.h1('GIỚI THIỆU / INTRODUCTION')

        self.p('Tiếng Việt', bold=True)
        self.p(
            'Tài liệu này mô tả chi tiết mô hình miền (Domain Model) của Auth Service — service trung tâm '
            'chịu trách nhiệm xác thực và phân quyền trong hệ thống microservices. Mỗi Aggregate Root '
            '(User, Role, RefreshToken) và Entity (Permission) được mô tả đầy đủ các thuộc tính bắt buộc, '
            'Value Object tương ứng, logic nghiệp vụ (business logic), và domain event phát sinh. '
            'Mục đích: giúp người đọc hiểu rõ mỗi class cần gì, tại sao cần, và cách chúng tương tác với nhau.'
        )

        self.p('English', bold=True)
        self.p(
            'This document details the Domain Model of the Auth Service — the central microservice '
            'responsible for authentication and authorization. Each Aggregate Root (User, Role, RefreshToken) '
            'and Entity (Permission) is described in full: required attributes, corresponding Value Objects, '
            'business logic methods, and domain events raised. Purpose: to help the reader understand what '
            'each class needs, why, and how they interact.'
        )

        self.h2('Quy ước / Conventions')
        self.bullets([
            'Aggregate Root (AR) — gốc tổng hợp, điểm vào duy nhất để thay đổi state của aggregate / '
            'Root of an aggregate cluster, single entry point for state changes.',
            'Entity — đối tượng có identity (id) / Object with an identity.',
            'Value Object (VO) — đối tượng bất biến, so sánh bằng giá trị / Immutable object compared by value.',
            'Domain Event — sự kiện phát sinh khi state thay đổi / Event raised upon state change.',
            'Factory Method — phương thức tĩnh tạo object thay cho constructor / Static creation method '
            'instead of direct constructor.',
        ])

        self.h2('Cấu trúc tài liệu / Document Structure')
        self.styled_table(
            ['Chương / Chapter', 'Nội dung / Content'],
            [
                ['1', 'User Aggregate — tổng hợp người dùng / User aggregate root'],
                ['2', 'Role Aggregate — tổng hợp vai trò + Permission entity / Role aggregate + Permission entity'],
                ['3', 'RefreshToken Aggregate — tổng hợp refresh token / Refresh token aggregate root'],
                ['4', 'Tổng kết quan hệ / Relationship Summary'],
            ]
        )

    # ========== HELPER: VO section ==========
    def describe_vo(self, vo_name, vo_purpose_vi, vo_purpose_en, fields, validations, methods=None, example=None):
        self.h3(f'{vo_name} — Value Object')

        self.p('Mục đích / Purpose', bold=True)
        self.p(f'Tiếng Việt: {vo_purpose_vi}')
        self.p(f'English: {vo_purpose_en}')

        self.p('Thuộc tính / Fields', bold=True)
        self.styled_table(
            ['Tên / Name', 'Kiểu / Type', 'Mô tả / Description'],
            fields
        )

        if validations:
            self.p('Ràng buộc / Validation Rules', bold=True)
            self.bullets(validations)

        if methods:
            self.p('Phương thức / Methods', bold=True)
            self.styled_table(
                ['Phương thức / Method', 'Mục đích / Purpose'],
                methods
            )

        if example:
            self.p('Ví dụ sử dụng / Usage Example', bold=True)
            self.code(example)

    # ========== CHAPTER 1: USER ==========
    def add_chapter_user(self):
        self.h1('CHƯƠNG 1: USER AGGREGATE')

        self.p('Tổng quan / Overview', bold=True)
        self.p(
            'Tiếng Việt: User là Aggregate Root trung tâm của Auth Service, đại diện cho một người dùng '
            'trong hệ thống. User quản lý thông tin cá nhân (tên đăng nhập, email, họ tên), trạng thái tài '
            'khoản, mật khẩu đã mã hóa, danh sách vai trò được gán, và tokenVersion dùng để vô hiệu hóa '
            'toàn bộ JWT của user khi cần (ví dụ: đổi mật khẩu, admin khóa tài khoản).'
        )
        self.p(
            'English: User is the central Aggregate Root of the Auth Service, representing a person in the '
            'system. It encapsulates personal identity (username, email, person name), account status, '
            'hashed password, assigned roles, and a tokenVersion field used to invalidate all JWT tokens '
            'for the user at once (e.g., on password change or admin-forced logout).'
        )

        self.h2('1.1. User.java — Aggregate Root')

        self.p('Thuộc tính bắt buộc / Required Attributes', bold=True)
        self.caption(1, 'Các thuộc tính của User Aggregate')
        self.styled_table(
            ['STT', 'Tên / Name', 'Kiểu / Type', 'Bắt buộc', 'Mô tả / Description'],
            [
                ['1', 'id', 'UserId (VO)', 'Có/Yes',
                 'Định danh duy nhất, được generate bởi DB (auto-increment). / Unique identity generated by DB.'],
                ['2', 'username', 'Username (VO)', 'Có/Yes',
                 'Tên đăng nhập, 3–50 ký tự, chỉ chấp nhận a-zA-Z0-9_-. / Login name, 3–50 chars, pattern a-zA-Z0-9_-.'],
                ['3', 'email', 'Email (VO)', 'Có/Yes',
                 'Địa chỉ email hợp lệ, được normalize lowercase. / Valid email, normalized to lowercase.'],
                ['4', 'password', 'Password (VO)', 'Có/Yes',
                 'Mật khẩu (raw khi đăng ký, encoded sau khi lưu DB). / Password (raw on register, encoded after persist).'],
                ['5', 'personName', 'PersonName (VO)', 'Có/Yes',
                 'Họ và tên đầy đủ của người dùng. / First name + last name of the user.'],
                ['6', 'accountStatus', 'AccountStatus (VO)', 'Có/Yes',
                 'Trạng thái tài khoản: enabled, locked, expired, lastLogin. / Account state: enabled, locked, expired, lastLogin.'],
                ['7', 'roleIds', 'Set<RoleId>', 'Có/Yes',
                 'Danh sách ID các role được gán cho user (ref cross-aggregate). / Set of role IDs (cross-aggregate reference).'],
                ['8', 'tokenVersion', 'int', 'Có/Yes',
                 'Phiên bản token, tăng lên để vô hiệu toàn bộ JWT cũ. / Token version — incremented to invalidate all JWTs.'],
                ['9', 'createdAt', 'Instant', 'Có/Yes',
                 'Thời điểm tạo tài khoản. / Account creation timestamp.'],
                ['10', 'updatedAt', 'Instant', 'Có/Yes',
                 'Thời điểm cập nhật gần nhất. / Last update timestamp.'],
                ['11', 'domainEvents', 'List<DomainEvent>', 'Không/No (derived)',
                 'Danh sách event phát sinh trong vòng đời aggregate. / Events raised during aggregate lifecycle.'],
            ]
        )

        self.p('Factory Methods', bold=True)
        self.styled_table(
            ['Phương thức / Method', 'Mục đích / Purpose'],
            [
                ['User.create(username, email, password, personName)',
                 'Tạo user mới khi đăng ký — accountStatus = ACTIVE, tokenVersion = 1, raise UserCreatedEvent. / '
                 'Create a new user on registration — defaults to active, tokenVersion=1, raises UserCreatedEvent.'],
                ['User.reconstitute(id, ..., tokenVersion, createdAt, updatedAt)',
                 'Tái tạo user từ DB (không raise event). / Reconstitute from persistence (no events raised).'],
            ]
        )

        self.p('Business Logic Methods', bold=True)
        self.styled_table(
            ['Phương thức', 'Mô tả / Description', 'Event phát sinh / Event'],
            [
                ['authenticate(rawPassword, encoder)',
                 'Xác thực mật khẩu; throw nếu tài khoản không active. / Verify password; throw if inactive.',
                 'UserLoggedInEvent (nếu thành công)'],
                ['recordLogin()',
                 'Ghi nhận lần đăng nhập thành công. / Record successful login.',
                 'UserLoggedInEvent'],
                ['changePassword(old, new, encoder)',
                 'Đổi mật khẩu; validate old password. / Change password with old password check.',
                 'PasswordChangedEvent'],
                ['updateEmail(newEmail)',
                 'Cập nhật email. / Update email.',
                 'EmailChangedEvent'],
                ['updatePersonName(newPersonName)',
                 'Cập nhật họ tên. / Update person name.',
                 '(none)'],
                ['lock() / unlock()',
                 'Khóa / mở khóa tài khoản. / Lock / unlock account.',
                 'AccountLocked/UnlockedEvent'],
                ['disable() / enable()',
                 'Vô hiệu hóa / kích hoạt tài khoản. / Disable / enable account.',
                 'AccountDisabled/EnabledEvent'],
                ['assignRole(roleId) / removeRole(roleId)',
                 'Gán / thu hồi vai trò. / Assign / remove role.',
                 'RoleAssigned/RemovedEvent'],
                ['hasRole(roleId)',
                 'Kiểm tra user có role cụ thể. / Check if user has a role.',
                 '(none — query)'],
                ['incrementTokenVersion()',
                 'Tăng tokenVersion — vô hiệu hóa TẤT CẢ JWT. / Increment tokenVersion — invalidate ALL JWTs.',
                 '(none)'],
                ['isActive()',
                 'Kiểm tra tài khoản có active. / Check if account is active.',
                 '(none — query)'],
            ]
        )

        self.p('Domain Events', bold=True)
        self.bullets([
            'UserCreatedEvent — phát khi tạo user mới / raised on new user',
            'UserLoggedInEvent — phát khi user đăng nhập thành công / raised on successful login',
            'PasswordChangedEvent — phát khi đổi mật khẩu / raised on password change',
            'EmailChangedEvent — phát khi đổi email / raised on email change',
            'AccountLockedEvent / AccountUnlockedEvent — khóa/mở khóa / lock/unlock',
            'AccountDisabledEvent / AccountEnabledEvent — vô hiệu/kích hoạt / disable/enable',
            'RoleAssignedEvent / RoleRemovedEvent — gán/thu hồi role / assign/remove role',
        ])

        # ─── Value Objects ───
        self.h2('1.2. Value Objects của User')

        self.describe_vo(
            '1.2.1. UserId',
            'Định danh duy nhất của user, đảm bảo type safety (tránh nhầm với RoleId, PermissionId).',
            'Unique user identity with compile-time type safety (cannot be confused with RoleId, PermissionId).',
            [['value', 'Long', 'Giá trị ID từ database / Database-generated ID']],
            [
                'Không được null / Cannot be null',
                'Phải dương (> 0) / Must be positive (> 0)',
            ],
            [
                ['UserId.of(Long value)', 'Factory method tạo từ giá trị DB / Create from DB value'],
                ['generate()', 'Không dùng — ID do DB tự tăng / Unused — DB auto-generates'],
            ],
            'UserId userId = UserId.of(1L);\nLong rawId = userId.getValue();'
        )

        self.describe_vo(
            '1.2.2. Username',
            'Tên đăng nhập của user, đảm bảo format và độ dài hợp lệ.',
            'User login name with format and length validation.',
            [['value', 'String', 'Tên đăng nhập (đã trim) / Login name (trimmed)']],
            [
                'Không null/empty / Not null or empty',
                'Độ dài 3–50 ký tự / Length 3–50 chars',
                'Chỉ chứa a-zA-Z0-9_- (regex ^[a-zA-Z0-9_-]+$) / Only a-zA-Z0-9_-',
            ],
            [['Username.of(String)', 'Factory với validation / Factory with validation']],
            'Username u = Username.of("john_doe");\n// Username.of("jo") → IllegalArgumentException (quá ngắn)'
        )

        self.describe_vo(
            '1.2.3. Email',
            'Địa chỉ email hợp lệ, tự động chuyển về lowercase.',
            'Valid email address, auto-normalized to lowercase.',
            [['value', 'String', 'Email đã normalize lowercase / Normalized lowercase email']],
            [
                'Không null/empty / Not null or empty',
                'Đúng format RFC (regex kiểm tra) / Matches RFC regex',
                'Tự động trim + lowercase / Auto trim + lowercase',
            ],
            [
                ['Email.of(String)', 'Factory với validation / Factory with validation'],
                ['getDomain()', 'Lấy phần sau @ (VD: gmail.com) / Get domain (e.g. gmail.com)'],
                ['getLocalPart()', 'Lấy phần trước @ (VD: admin) / Get local part (e.g. admin)'],
            ],
            'Email e = Email.of("Admin@GMAIL.com");\ne.getValue();      // "admin@gmail.com"\ne.getDomain();     // "gmail.com"\ne.getLocalPart();  // "admin"'
        )

        self.describe_vo(
            '1.2.4. Password',
            'Mật khẩu với 2 trạng thái: raw (chưa mã hóa) và encoded (BCrypt hash). Phân biệt 2 trạng thái '
            'để validate khác nhau và tránh double-encode.',
            'Password with two states: raw (unencoded) and encoded (BCrypt hash). Different validations apply '
            'and prevents accidental double-encoding.',
            [
                ['value', 'String', 'Chuỗi mật khẩu / Password string'],
                ['encoded', 'boolean', 'true nếu đã BCrypt hash / true if BCrypt-hashed'],
            ],
            [
                'Raw: độ dài 8–100, có ít nhất 1 chữ và 1 số / Raw: 8–100 chars, >=1 letter and >=1 digit',
                'Encoded: không validate format (là BCrypt hash) / Encoded: no format validation',
            ],
            [
                ['Password.createRaw(String)', 'Từ người dùng nhập (validate đầy đủ) / From user input (full validation)'],
                ['Password.createEncoded(String)', 'Từ DB (BCrypt hash, không validate) / From DB (BCrypt hash, no validation)'],
                ['needsEncoding()', 'Kiểm tra có cần encode trước khi lưu / Whether encoding is needed'],
                ['toString()', 'Ẩn giá trị thật (security) / Hides real value for security'],
            ],
            'Password raw = Password.createRaw("Pass1234");\nraw.needsEncoding();  // true\nPassword hashed = Password.createEncoded("$2a$10$...");\nhashed.needsEncoding();  // false'
        )

        self.describe_vo(
            '1.2.5. PersonName',
            'Họ và tên đầy đủ của người dùng, ghép firstName + lastName.',
            'Full name composed of first name + last name.',
            [
                ['firstName', 'String', 'Tên / First name'],
                ['lastName', 'String', 'Họ / Last name'],
            ],
            [
                'firstName không null/empty / firstName not null or empty',
                'lastName không null/empty / lastName not null or empty',
                'Tự động trim / Auto-trimmed',
            ],
            [
                ['PersonName.of(firstName, lastName)', 'Factory / Factory method'],
                ['getFullName()', 'Trả "firstName lastName" / Returns "firstName lastName"'],
            ],
            'PersonName n = PersonName.of("John", "Doe");\nn.getFullName();  // "John Doe"'
        )

        self.describe_vo(
            '1.2.6. AccountStatus',
            'Trạng thái tài khoản với 4 cờ bảo mật tương thích Spring Security UserDetails. Immutable — '
            'mỗi lần thay đổi tạo object mới.',
            'Account status with 4 security flags compatible with Spring Security UserDetails. Immutable — '
            'every change returns a new object.',
            [
                ['enabled', 'boolean', 'Tài khoản được kích hoạt / Account enabled'],
                ['accountNonExpired', 'boolean', 'Tài khoản chưa hết hạn / Account not expired'],
                ['accountNonLocked', 'boolean', 'Tài khoản chưa bị khóa / Account not locked'],
                ['credentialsNonExpired', 'boolean', 'Mật khẩu chưa hết hạn / Credentials not expired'],
                ['lastLogin', 'Instant', 'Thời điểm login gần nhất / Last login timestamp'],
            ],
            [],
            [
                ['createActive()', 'Tất cả flag = true, lastLogin=null / All flags true, lastLogin null'],
                ['createLocked()', 'accountNonLocked = false / accountNonLocked false'],
                ['createDisabled()', 'enabled = false / enabled false'],
                ['of(enabled, ..., lastLogin)', 'Tùy chỉnh hoàn toàn / Fully custom'],
                ['lock() / unlock()', 'Trả object mới với accountNonLocked false/true / Returns new object with flag changed'],
                ['disable() / enable()', 'Trả object mới với enabled false/true / Returns new object with enabled changed'],
                ['withLastLogin(Instant)', 'Trả object mới với lastLogin mới / Returns new object with updated lastLogin'],
                ['isActive()', 'true nếu cả 4 flag đều true / true if all 4 flags are true'],
            ],
            'AccountStatus s = AccountStatus.createActive();\nAccountStatus locked = s.lock();    // new object\nlocked.isActive();  // false (accountNonLocked=false)'
        )

    # ========== CHAPTER 2: ROLE + PERMISSION ==========
    def add_chapter_role(self):
        self.h1('CHƯƠNG 2: ROLE AGGREGATE + PERMISSION ENTITY')

        self.p('Tổng quan / Overview', bold=True)
        self.p(
            'Tiếng Việt: Role đại diện cho một vai trò trong hệ thống (VD: ROLE_ADMIN, ROLE_USER). Mỗi Role '
            'có thể có nhiều Permission được gán; tập hợp permission của các role mà user sở hữu tạo nên '
            'bộ quyền hiệu dụng của user (RBAC). Permission là Entity mô tả một quyền cụ thể dựa trên '
            'cặp (resource, action), ví dụ (USER, READ) = USER_READ.'
        )
        self.p(
            'English: Role represents a role in the system (e.g., ROLE_ADMIN, ROLE_USER). Each role can have '
            'multiple Permissions assigned; the union of permissions across a user\'s roles forms the user\'s '
            'effective authority set (RBAC). Permission is an Entity describing a concrete right based on a '
            '(resource, action) pair, e.g. (USER, READ) = USER_READ.'
        )

        self.h2('2.1. Role.java — Aggregate Root')

        self.p('Thuộc tính / Attributes', bold=True)
        self.caption(2, 'Các thuộc tính của Role Aggregate')
        self.styled_table(
            ['STT', 'Tên / Name', 'Kiểu / Type', 'Bắt buộc', 'Mô tả / Description'],
            [
                ['1', 'id', 'RoleId (VO)', 'Có/Yes', 'Định danh role / Role identity'],
                ['2', 'name', 'RoleName (VO)', 'Có/Yes', 'Tên role (VD: ROLE_ADMIN) / Role name (prefix ROLE_)'],
                ['3', 'description', 'String', 'Không/No', 'Mô tả vai trò / Role description'],
                ['4', 'permissionIds', 'Set<PermissionId>', 'Có/Yes',
                 'ID các permission được gán / Assigned permission IDs'],
                ['5', 'createdAt', 'Instant', 'Có/Yes', 'Thời điểm tạo / Creation timestamp'],
                ['6', 'updatedAt', 'Instant', 'Có/Yes', 'Thời điểm cập nhật / Last update timestamp'],
                ['7', 'domainEvents', 'List<DomainEvent>', 'Không/No (derived)', 'Event phát sinh / Raised events'],
            ]
        )

        self.p('Business Logic Methods', bold=True)
        self.styled_table(
            ['Phương thức', 'Mô tả / Description', 'Event'],
            [
                ['Role.create(name, description)', 'Tạo role mới / Create new role', 'RoleCreatedEvent'],
                ['Role.reconstitute(...)', 'Từ DB (no events) / From DB (no events)', '(none)'],
                ['grantPermission(permissionId)', 'Gán permission / Grant permission', 'PermissionGrantedEvent'],
                ['revokePermission(permissionId)', 'Thu hồi permission / Revoke permission', 'PermissionRevokedEvent'],
                ['hasPermission(permissionId)', 'Kiểm tra có permission / Has permission check', '(query)'],
                ['updateDescription(newDesc)', 'Cập nhật mô tả / Update description', '(none)'],
            ]
        )

        self.h2('2.2. Permission.java — Entity')

        self.p('Thuộc tính / Attributes', bold=True)
        self.caption(2, 'Các thuộc tính của Permission Entity')
        self.styled_table(
            ['STT', 'Tên / Name', 'Kiểu / Type', 'Bắt buộc', 'Mô tả / Description'],
            [
                ['1', 'id', 'PermissionId (VO)', 'Có/Yes', 'Định danh / Identity'],
                ['2', 'name', 'PermissionName (VO)', 'Có/Yes',
                 'Tên được ghép từ resource_action / Composed from resource_action'],
                ['3', 'resource', 'String', 'Có/Yes',
                 'Đối tượng: USER, PRODUCT, ORDER... / Resource type'],
                ['4', 'action', 'String', 'Có/Yes',
                 'Hành động: READ, WRITE, DELETE... / Action type'],
                ['5', 'description', 'String', 'Không/No', 'Mô tả / Description'],
                ['6', 'createdAt', 'Instant', 'Có/Yes', 'Thời điểm tạo / Creation timestamp'],
                ['7', 'updatedAt', 'Instant', 'Có/Yes', 'Thời điểm cập nhật / Last update timestamp'],
            ]
        )

        self.p('Methods', bold=True)
        self.styled_table(
            ['Phương thức', 'Mô tả / Description'],
            [
                ['Permission.create(resource, action, description)', 'Tạo permission mới / Create new permission'],
                ['Permission.reconstitute(...)', 'Từ DB / From DB'],
                ['grants(resource, action)', 'Kiểm tra có cho phép resource+action / Checks resource+action'],
                ['updateDescription(newDesc)', 'Cập nhật mô tả / Update description'],
            ]
        )

        # ─── VOs ───
        self.h2('2.3. Value Objects')

        self.describe_vo(
            '2.3.1. RoleId',
            'Định danh role, đảm bảo type safety.',
            'Role identity, ensures compile-time type safety.',
            [['value', 'Long', 'ID từ DB / DB-generated ID']],
            ['Không null / Not null', 'Phải dương / Must be positive'],
            [['RoleId.of(Long)', 'Factory / Factory']],
            'RoleId rid = RoleId.of(1L);'
        )

        self.describe_vo(
            '2.3.2. RoleName',
            'Tên role, tự động thêm prefix ROLE_ và uppercase.',
            'Role name, auto-prefixed with ROLE_ and uppercased.',
            [['value', 'String', 'Tên role có prefix (VD: ROLE_ADMIN) / Prefixed name']],
            [
                'Không null/empty / Not null or empty',
                'Tự động thêm ROLE_ nếu thiếu / Auto-adds ROLE_ prefix',
                'Tự động uppercase / Auto-uppercase',
            ],
            [
                ['RoleName.of(String)', 'Factory / Factory'],
                ['RoleName.admin() / user() / manager()', 'Shortcut cho 3 role phổ biến / Shortcuts for common roles'],
                ['getSimpleName()', 'Bỏ prefix ROLE_ (VD: ADMIN) / Strip ROLE_ prefix'],
            ],
            'RoleName r1 = RoleName.of("admin");   // "ROLE_ADMIN"\nRoleName r2 = RoleName.of("ROLE_USER"); // "ROLE_USER" (không thêm lần nữa)\nr1.getSimpleName();  // "ADMIN"'
        )

        self.describe_vo(
            '2.3.3. PermissionId',
            'Định danh permission.',
            'Permission identity.',
            [['value', 'Long', 'ID từ DB / DB-generated ID']],
            ['Không null / Not null', 'Phải dương / Must be positive'],
            [['PermissionId.of(Long)', 'Factory / Factory']],
            'PermissionId pid = PermissionId.of(10L);'
        )

        self.describe_vo(
            '2.3.4. PermissionName',
            'Tên permission được ghép từ resource và action theo format RESOURCE_ACTION.',
            'Permission name composed from resource and action as RESOURCE_ACTION.',
            [
                ['resource', 'String', 'Đối tượng (USER, PRODUCT...) / Resource (USER, PRODUCT...)'],
                ['action', 'String', 'Hành động (READ, WRITE...) / Action (READ, WRITE...)'],
                ['value', 'String', 'Chuỗi ghép resource_action / Composed resource_action'],
            ],
            [
                'resource không null/empty / resource not null or empty',
                'action không null/empty / action not null or empty',
                'Tự động uppercase cả resource và action / Auto-uppercase both',
            ],
            [
                ['PermissionName.of(resource, action)', 'Từ 2 phần / From two parts'],
                ['PermissionName.fromString("USER_READ")', 'Parse từ chuỗi / Parse from string'],
                ['isForResource(name)', 'Kiểm tra resource / Check resource match'],
                ['allowsAction(name)', 'Kiểm tra action / Check action match'],
            ],
            'PermissionName p = PermissionName.of("user", "read");  // value="USER_READ"\np.isForResource("USER");     // true\np.allowsAction("WRITE");     // false\n\nPermissionName p2 = PermissionName.fromString("PRODUCT_DELETE");'
        )

    # ========== CHAPTER 3: REFRESH TOKEN ==========
    def add_chapter_token(self):
        self.h1('CHƯƠNG 3: REFRESHTOKEN AGGREGATE')

        self.p('Tổng quan / Overview', bold=True)
        self.p(
            'Tiếng Việt: RefreshToken là Aggregate Root quản lý vòng đời của refresh token với các cơ chế '
            'bảo mật nâng cao: rotation (xoay token mỗi lần sử dụng), family tracking (nhóm các token '
            'cùng session), và reuse detection (phát hiện tấn công khi token đã revoke bị sử dụng lại). '
            'Mỗi refresh token có generation number (thứ tự trong family) để phát hiện việc dùng lại '
            'token cũ sau khi đã rotate.'
        )
        self.p(
            'English: RefreshToken is the aggregate root managing refresh token lifecycle with advanced '
            'security: rotation (new token on each use), family tracking (grouping tokens of the same '
            'session), and reuse detection (catching attacks when a revoked token is replayed). Each token '
            'carries a generation number within its family to detect use of stale tokens after rotation.'
        )

        self.h2('3.1. RefreshToken.java — Aggregate Root')

        self.p('Thuộc tính / Attributes', bold=True)
        self.caption(3, 'Các thuộc tính của RefreshToken Aggregate')
        self.styled_table(
            ['STT', 'Tên / Name', 'Kiểu / Type', 'Bắt buộc', 'Mô tả / Description'],
            [
                ['1', 'id', 'TokenId (VO)', 'Có/Yes',
                 'Định danh trong DB / DB-generated identity'],
                ['2', 'tokenValue', 'TokenValue (VO)', 'Có/Yes',
                 'Giá trị token (UUID) gửi cho client / Token value (UUID) sent to client'],
                ['3', 'userId', 'UserId (VO)', 'Có/Yes',
                 'User sở hữu token / Owning user'],
                ['4', 'expiry', 'TokenExpiry (VO)', 'Có/Yes',
                 'Thời điểm hết hạn / Expiry timestamp'],
                ['5', 'revoked', 'boolean', 'Có/Yes',
                 'true nếu đã thu hồi / true if revoked'],
                ['6', 'revokedAt', 'Instant', 'Không/No',
                 'Thời điểm thu hồi (nếu có) / Revocation timestamp if any'],
                ['7', 'revokedReason', 'RevokedReason (VO)', 'Không/No',
                 'Lý do thu hồi / Revocation reason'],
                ['8', 'family', 'TokenFamily (VO)', 'Có/Yes',
                 'ID family dùng để detect reuse / Family ID for reuse detection'],
                ['9', 'generation', 'GenerationNumber (VO)', 'Có/Yes',
                 'Thứ tự rotation trong family / Rotation depth in family'],
                ['10', 'createdAt', 'Instant', 'Có/Yes',
                 'Thời điểm tạo / Creation timestamp'],
                ['11', 'domainEvents', 'List<DomainEvent>', 'Không/No (derived)',
                 'Event phát sinh / Raised events'],
            ]
        )

        self.p('Factory Methods', bold=True)
        self.styled_table(
            ['Phương thức', 'Mục đích / Purpose'],
            [
                ['RefreshToken.create(userId, expiryDays)',
                 'Tạo token đầu tiên sau login — family mới, generation 0. / Create first token after login — new family, generation 0.'],
                ['RefreshToken.rotate(oldToken, expiryDays)',
                 'Xoay token — giữ family, tăng generation +1. / Rotate — keep family, increment generation +1.'],
                ['RefreshToken.reconstitute(...)',
                 'Tái tạo từ DB / Reconstitute from DB'],
            ]
        )

        self.p('Business Logic', bold=True)
        self.styled_table(
            ['Phương thức', 'Mô tả / Description'],
            [
                ['verifyValidity()',
                 'Throw nếu revoked hoặc expired / Throw if revoked or expired'],
                ['isValid()',
                 'true khi chưa revoke và chưa hết hạn / true if not revoked and not expired'],
                ['revoke(reason) / revoke()',
                 'Đánh dấu revoked với reason (mặc định NORMAL) / Mark revoked with a reason'],
                ['isReuseAttempt()',
                 'true nếu token này đã revoked mà đang bị dùng lại / true if already revoked but being used'],
                ['belongsTo(userId)',
                 'Token có thuộc user này / Ownership check'],
                ['willExpireSoon(seconds)',
                 'Sẽ hết hạn trong X giây tới / Will expire within X seconds'],
                ['getRemainingSeconds()',
                 'Số giây còn lại / Remaining seconds until expiry'],
                ['wasRevokedForSecurity()',
                 'Bị revoke vì lý do bảo mật (REUSE/FAMILY_REVOKED)? / Was revoked for security reason?'],
            ]
        )

        self.p('Domain Events', bold=True)
        self.bullets([
            'TokenCreatedEvent — phát khi tạo token mới (login) / raised on new token creation',
            'TokenRefreshedEvent — phát khi rotate / raised on rotation',
            'TokenRevokedEvent — phát khi revoke / raised on revocation',
        ])

        # ─── VOs ───
        self.h2('3.2. Value Objects')

        self.describe_vo(
            '3.2.1. TokenId',
            'Định danh token trong DB.',
            'Token identity in DB.',
            [['value', 'Long', 'ID từ DB / DB ID']],
            ['Không null, phải dương / Not null, must be positive'],
            [['TokenId.of(Long)', 'Factory / Factory']],
            'TokenId tid = TokenId.of(42L);'
        )

        self.describe_vo(
            '3.2.2. TokenValue',
            'Giá trị token thực (UUID) gửi cho client. Không in ra log toàn bộ để tránh lộ token.',
            'Actual token value (UUID) sent to client. toString() hides full value for security.',
            [['value', 'String', 'UUID string / UUID string']],
            ['Không null/empty / Not null or empty', 'Tự động trim / Auto-trimmed'],
            [
                ['TokenValue.of(String)', 'Từ chuỗi có sẵn / From existing string'],
                ['TokenValue.generate()', 'Tạo UUID mới / Generate new UUID'],
                ['toString()', 'Chỉ hiển thị 8 ký tự đầu + "..." / Shows only first 8 chars + "..."'],
            ],
            'TokenValue tv = TokenValue.generate();\ntv.toString();  // "TokenValue{a3f8e9d2...}" (che phần cuối)'
        )

        self.describe_vo(
            '3.2.3. TokenExpiry',
            'Thời điểm hết hạn của token, bao bọc logic kiểm tra hết hạn.',
            'Token expiry instant with built-in expiration logic.',
            [['expiryDate', 'Instant', 'Thời điểm hết hạn / Expiry timestamp']],
            ['Không null / Not null'],
            [
                ['TokenExpiry.of(Instant)', 'Factory trực tiếp / Direct factory'],
                ['fromDaysFromNow(int)', 'Từ bây giờ + N ngày / Now + N days'],
                ['fromHoursFromNow(int)', 'Từ bây giờ + N giờ / Now + N hours'],
                ['fromMinutesFromNow(int)', 'Từ bây giờ + N phút / Now + N minutes'],
                ['isExpired()', 'Đã hết hạn chưa? / Is expired?'],
                ['isValid()', 'Chưa hết hạn? (= !isExpired) / Not expired?'],
                ['getRemainingSeconds()', 'Số giây còn lại / Remaining seconds'],
                ['willExpireWithin(seconds)', 'Sẽ hết hạn trong X giây? / Will expire within X seconds?'],
            ],
            'TokenExpiry e = TokenExpiry.fromDaysFromNow(7);\ne.isExpired();               // false\ne.getRemainingSeconds();     // ~604800\ne.willExpireWithin(300);     // false (còn 7 ngày)'
        )

        self.describe_vo(
            '3.2.4. TokenFamily',
            'ID chung của tất cả token trong cùng login session. Khi phát hiện reuse attack, tất cả token '
            'trong cùng family sẽ bị revoke (defense in depth).',
            'Shared ID of all tokens from the same login session. When reuse is detected, every token in the '
            'same family is revoked (family revocation pattern).',
            [['value', 'String', 'UUID của family / Family UUID']],
            [
                'Không null/empty / Not null or empty',
                'Phải là UUID hợp lệ (validate bằng UUID.fromString) / Must be a valid UUID',
            ],
            [
                ['TokenFamily.of(String)', 'Từ persistence / From persistence'],
                ['TokenFamily.generate()', 'Family mới khi login / New family on login'],
                ['isSameFamily(other)', 'So sánh family / Compare family'],
            ],
            'TokenFamily f = TokenFamily.generate();\n// "a3f8e9d2-5b6c-4f1a-9e7d-3c2b1a5d8f9e"'
        )

        self.describe_vo(
            '3.2.5. GenerationNumber',
            'Số thứ tự rotation trong một family, bắt đầu từ 0 (root), tăng +1 mỗi lần rotate. Phát hiện '
            'ai đó dùng token cũ (generation thấp hơn current) → nghi bị tấn công.',
            'Rotation depth within a family. Starts at 0 (root), increments by 1 per rotation. If someone '
            'uses an older generation after newer one exists → suspected attack.',
            [['value', 'int', 'Số thứ tự (>= 0) / Sequence number (>= 0)']],
            ['Phải >= 0 / Must be >= 0', 'Không được overflow (MAX_VALUE) / Must not overflow'],
            [
                ['GenerationNumber.of(int)', 'Từ giá trị có sẵn / From value'],
                ['GenerationNumber.root()', 'Value = 0 (token đầu tiên) / Value = 0 (root)'],
                ['isRoot()', 'Có phải generation 0? / Is root?'],
                ['next()', 'Tạo generation kế (value+1) / Next generation'],
                ['isAfter / isBefore / isSameAs', 'So sánh / Comparison helpers'],
                ['difference(other)', 'Khoảng cách signed / Signed distance'],
            ],
            'GenerationNumber g0 = GenerationNumber.root();   // 0\nGenerationNumber g1 = g0.next();                 // 1\ng1.isAfter(g0);      // true\ng0.difference(g1);   // -1'
        )

        self.describe_vo(
            '3.2.6. RevokedReason',
            'Lý do revoke token. Tập hợp cố định (sealed) gồm 5 loại; một số loại là security-related '
            '(REUSE_DETECTED, FAMILY_REVOKED) kích hoạt xử lý nghiêm ngặt hơn.',
            'Revocation reason. Sealed set of 5 known reasons; security-related ones (REUSE_DETECTED, '
            'FAMILY_REVOKED) trigger stricter flows.',
            [['value', 'String', 'Tên lý do (uppercase) / Reason code (uppercase)']],
            [
                '5 giá trị hợp lệ: NORMAL, REUSE_DETECTED, FAMILY_REVOKED, USER_INITIATED, EXPIRED',
                'Tự động uppercase + trim / Auto-uppercase and trim',
            ],
            [
                ['RevokedReason.of(String)', 'Factory với normalize / Factory with normalization'],
                ['isSecurityRelated()', 'REUSE_DETECTED hoặc FAMILY_REVOKED / REUSE or FAMILY revoked'],
                ['isNormal()', 'Là rotation bình thường? / Is normal rotation?'],
                ['shouldRevokeFamily()', 'Có cần revoke cả family? (chỉ REUSE_DETECTED) / Should cascade to family?'],
            ],
            'RevokedReason r = RevokedReason.REUSE_DETECTED;\nr.isSecurityRelated();   // true\nr.shouldRevokeFamily();  // true → revoke toàn bộ family'
        )

    # ========== CHAPTER 4: RELATIONSHIPS ==========
    def add_chapter_relationships(self):
        self.h1('CHƯƠNG 4: TỔNG KẾT QUAN HỆ / RELATIONSHIP SUMMARY')

        self.p('Tiếng Việt', bold=True)
        self.p(
            'Chương này tóm tắt quan hệ giữa các Aggregate, Entity và Value Object trong Auth Service. '
            'Tham chiếu cross-aggregate luôn thực hiện qua ID (VO) — không bao giờ reference trực tiếp '
            'aggregate khác trong field. Điều này đảm bảo mỗi aggregate có thể tải và thay đổi độc lập.'
        )

        self.p('English', bold=True)
        self.p(
            'This chapter summarizes relationships between Aggregates, Entities, and Value Objects in the '
            'Auth Service. Cross-aggregate references always go through IDs (VOs) — never by direct object '
            'reference — so each aggregate can be loaded and modified independently.'
        )

        self.h2('4.1. Sơ đồ quan hệ / Relationship Diagram')
        self.code(
            '┌──────────────────┐\n'
            '│      User        │  Aggregate Root\n'
            '├──────────────────┤\n'
            '│ id: UserId       │\n'
            '│ username         │\n'
            '│ email            │\n'
            '│ password         │\n'
            '│ personName       │\n'
            '│ accountStatus    │\n'
            '│ roleIds: Set ────┼──────┐\n'
            '│ tokenVersion     │      │ (cross-aggregate ref via ID)\n'
            '└──────────────────┘      │\n'
            '                          ▼\n'
            '                ┌──────────────────┐\n'
            '                │      Role        │  Aggregate Root\n'
            '                ├──────────────────┤\n'
            '                │ id: RoleId       │\n'
            '                │ name             │\n'
            '                │ permissionIds ───┼───┐\n'
            '                └──────────────────┘   │\n'
            '                                       ▼\n'
            '                              ┌──────────────────┐\n'
            '                              │   Permission     │  Entity\n'
            '                              ├──────────────────┤\n'
            '                              │ id: PermissionId │\n'
            '                              │ name             │\n'
            '                              │ resource, action │\n'
            '                              └──────────────────┘\n'
            '\n'
            '┌──────────────────────┐\n'
            '│   RefreshToken       │  Aggregate Root (độc lập)\n'
            '├──────────────────────┤\n'
            '│ id: TokenId          │\n'
            '│ tokenValue           │\n'
            '│ userId ──────────────┼──→ User (ref qua ID)\n'
            '│ expiry               │\n'
            '│ family               │\n'
            '│ generation           │\n'
            '│ revoked, revokedAt   │\n'
            '│ revokedReason        │\n'
            '└──────────────────────┘\n'
        )

        self.h2('4.2. Bảng tổng hợp / Summary Table')
        self.caption(4, 'Tổng hợp tất cả VO và aggregate/entity sử dụng')
        self.styled_table(
            ['Aggregate/Entity', 'VO thuộc về / Owned VOs', 'VO cross-ref / Cross-ref VOs'],
            [
                ['User (AR)',
                 'UserId, Username, Email, Password, PersonName, AccountStatus',
                 'RoleId (Set)'],
                ['Role (AR)',
                 'RoleId, RoleName',
                 'PermissionId (Set)'],
                ['Permission (Entity)',
                 'PermissionId, PermissionName',
                 '(none)'],
                ['RefreshToken (AR)',
                 'TokenId, TokenValue, TokenExpiry, TokenFamily, GenerationNumber, RevokedReason',
                 'UserId'],
            ]
        )

        self.h2('4.3. Quy tắc thiết kế / Design Rules')
        self.bullets([
            'Mỗi Aggregate có Aggregate Root duy nhất — điểm vào duy nhất để thay đổi state. / '
            'Each Aggregate has a single Aggregate Root — the only entry point for state changes.',
            'Tham chiếu cross-aggregate luôn qua ID (VO), không reference trực tiếp. / '
            'Cross-aggregate references are always by ID (VO), never direct.',
            'VO immutable — mọi method "thay đổi" phải trả về object mới. / '
            'VOs are immutable — any "mutating" method must return a new instance.',
            'Constructor private, dùng factory method để kiểm soát khởi tạo. / '
            'Constructors are private; use factory methods to control instantiation.',
            'Mọi business logic sống trong aggregate — không đẩy xuống application hoặc infrastructure. / '
            'Business logic lives inside the aggregate — never in application or infrastructure layers.',
            'Raise domain event khi state thay đổi có ý nghĩa nghiệp vụ. / '
            'Raise domain events when state changes are business-meaningful.',
        ])

        self.h2('4.4. Ví dụ tổng hợp / Comprehensive Example')
        self.p('Tạo user mới, gán role ADMIN có 1 permission USER_READ, rồi login lấy refresh token:', bold=True)
        self.code(
            '// 1. Tạo user\n'
            'User user = User.create(\n'
            '    Username.of("john_doe"),\n'
            '    Email.of("john@example.com"),\n'
            '    Password.createRaw("Pass1234"),\n'
            '    PersonName.of("John", "Doe")\n'
            ');\n'
            '\n'
            '// 2. Tạo role ADMIN\n'
            'Role adminRole = Role.create(\n'
            '    RoleName.admin(),\n'
            '    "Administrator role with full access"\n'
            ');\n'
            '\n'
            '// 3. Tạo permission USER_READ\n'
            'Permission userRead = Permission.create(\n'
            '    "USER", "READ", "Read user information"\n'
            ');\n'
            '\n'
            '// 4. Gán permission vào role (cần PermissionId sau khi save)\n'
            'adminRole.grantPermission(userRead.getId());\n'
            '\n'
            '// 5. Gán role cho user\n'
            'user.assignRole(adminRole.getId());\n'
            '\n'
            '// 6. Sau khi user login, tạo refresh token\n'
            'RefreshToken token = RefreshToken.create(user.getId(), 7);  // 7 ngày\n'
            '\n'
            '// 7. Khi refresh: rotate token\n'
            'RefreshToken newToken = RefreshToken.rotate(token, 7);\n'
            'token.revoke(RevokedReason.NORMAL);  // revoke token cũ\n'
            '\n'
            '// 8. Khi nghi có reuse attack:\n'
            'if (token.isReuseAttempt() && token.wasRevokedForSecurity()) {\n'
            '    // Revoke toàn bộ family\n'
            '    tokenRepo.revokeFamily(token.getFamily());\n'
            '}\n'
        )

    # ========== GENERATE ==========
    def generate(self, output_path):
        self.add_cover()
        self.add_intro()
        self.add_chapter_user()
        self.add_chapter_role()
        self.add_chapter_token()
        self.add_chapter_relationships()
        self.doc.save(output_path)


if __name__ == '__main__':
    generator = DomainModelDocGenerator()
    output = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                          'DomainModel_AuthService.docx')
    generator.generate(output)
    print(f'Generated: {output}')
