#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Chuyển deployment-guide.md thành file .docx chuyên nghiệp"""

import re, os
from docx import Document
from docx.shared import Pt, Inches, RGBColor, Cm
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_LINE_SPACING
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml.ns import qn
from docx.oxml import OxmlElement

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
MD_PATH = os.path.join(SCRIPT_DIR, "deployment-guide.md")
OUTPUT_PATH = os.path.join(SCRIPT_DIR, "Huong_Dan_Trien_Khai_Microservices.docx")

# ──────────────────────── STYLES ────────────────────────

def set_cell_shading(cell, color):
    shading = OxmlElement('w:shd')
    shading.set(qn('w:fill'), color)
    shading.set(qn('w:val'), 'clear')
    cell._tc.get_or_add_tcPr().append(shading)

def set_cell_border(cell, **kwargs):
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    tcBorders = OxmlElement('w:tcBorders')
    for edge in ('start', 'top', 'end', 'bottom'):
        if edge in kwargs:
            element = OxmlElement(f'w:{edge}')
            for k, v in kwargs[edge].items():
                element.set(qn(f'w:{k}'), str(v))
            tcBorders.append(element)
    tcPr.append(tcBorders)

def setup_styles(doc):
    style = doc.styles['Normal']
    font = style.font
    font.name = 'Calibri'
    font.size = Pt(11)
    font.color.rgb = RGBColor(0x33, 0x33, 0x33)
    pf = style.paragraph_format
    pf.space_after = Pt(4)
    pf.line_spacing_rule = WD_LINE_SPACING.MULTIPLE
    pf.line_spacing = 1.15

    for level in range(1, 4):
        sname = f'Heading {level}'
        hs = doc.styles[sname]
        hf = hs.font
        hf.name = 'Calibri'
        hf.bold = True
        hf.color.rgb = RGBColor(0x1A, 0x5B, 0x8C)
        if level == 1:
            hf.size = Pt(22)
            hs.paragraph_format.space_before = Pt(24)
            hs.paragraph_format.space_after = Pt(12)
        elif level == 2:
            hf.size = Pt(16)
            hs.paragraph_format.space_before = Pt(18)
            hs.paragraph_format.space_after = Pt(8)
        else:
            hf.size = Pt(13)
            hs.paragraph_format.space_before = Pt(12)
            hs.paragraph_format.space_after = Pt(6)

def add_code_block(doc, code_text):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(4)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.left_indent = Cm(0.5)
    run = p.add_run(code_text.rstrip())
    run.font.name = 'Consolas'
    run.font.size = Pt(9)
    run.font.color.rgb = RGBColor(0x1E, 0x1E, 0x1E)
    # Background shading
    shading = OxmlElement('w:shd')
    shading.set(qn('w:fill'), 'F0F0F0')
    shading.set(qn('w:val'), 'clear')
    p._p.get_or_add_pPr().append(shading)

def add_table_from_rows(doc, headers, rows):
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = 'Table Grid'
    table.alignment = WD_TABLE_ALIGNMENT.CENTER

    # Header row
    for i, h in enumerate(headers):
        cell = table.rows[0].cells[i]
        cell.text = ''
        p = cell.paragraphs[0]
        run = p.add_run(h.strip())
        run.bold = True
        run.font.size = Pt(10)
        run.font.name = 'Calibri'
        run.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_cell_shading(cell, '1A5B8C')

    # Data rows
    for ri, row in enumerate(rows):
        for ci, val in enumerate(row):
            cell = table.rows[ri + 1].cells[ci]
            cell.text = ''
            p = cell.paragraphs[0]
            run = p.add_run(val.strip())
            run.font.size = Pt(10)
            run.font.name = 'Calibri'
            if ri % 2 == 1:
                set_cell_shading(cell, 'F2F7FB')

    doc.add_paragraph()  # spacing after table

def add_cover_page(doc):
    for _ in range(6):
        doc.add_paragraph()

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('HƯỚNG DẪN TRIỂN KHAI')
    run.font.size = Pt(32)
    run.font.bold = True
    run.font.color.rgb = RGBColor(0x1A, 0x5B, 0x8C)
    run.font.name = 'Calibri'

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run('HỆ THỐNG MICROSERVICES E-COMMERCE')
    run.font.size = Pt(20)
    run.font.bold = True
    run.font.color.rgb = RGBColor(0x2C, 0x80, 0xB4)
    run.font.name = 'Calibri'

    doc.add_paragraph()

    info = [
        ('Phiên bản:', '1.0.0'),
        ('Ngày cập nhật:', '18/03/2026'),
        ('Công nghệ:', 'Java 21 · Spring Boot 3 · Docker · Kubernetes · Terraform'),
        ('Đối tượng:', 'Developer / DevOps Engineer'),
    ]
    for label, value in info:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        run = p.add_run(f'{label} ')
        run.font.size = Pt(12)
        run.font.bold = True
        run.font.color.rgb = RGBColor(0x55, 0x55, 0x55)
        run = p.add_run(value)
        run.font.size = Pt(12)
        run.font.color.rgb = RGBColor(0x33, 0x33, 0x33)

    doc.add_page_break()

# ──────────────────────── PARSER ────────────────────────

def parse_md_table(lines, start_idx):
    """Parse markdown table starting at start_idx, return (headers, rows, end_idx)"""
    headers = [c.strip() for c in lines[start_idx].strip().strip('|').split('|')]
    # Skip separator line
    rows = []
    i = start_idx + 2
    while i < len(lines) and '|' in lines[i] and lines[i].strip().startswith('|'):
        cols = [c.strip() for c in lines[i].strip().strip('|').split('|')]
        rows.append(cols)
        i += 1
    return headers, rows, i

def convert_md_to_docx():
    doc = Document()
    setup_styles(doc)

    # Page setup
    section = doc.sections[0]
    section.page_width = Cm(21)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(2)
    section.bottom_margin = Cm(2)
    section.left_margin = Cm(2.5)
    section.right_margin = Cm(2)

    # Cover page
    add_cover_page(doc)

    # Read markdown
    with open(MD_PATH, 'r', encoding='utf-8') as f:
        lines = f.readlines()

    i = 0
    in_code_block = False
    code_buffer = []
    skip_toc = False

    while i < len(lines):
        line = lines[i]
        stripped = line.rstrip('\n')

        # Code blocks
        if stripped.startswith('```'):
            if in_code_block:
                # End code block
                add_code_block(doc, '\n'.join(code_buffer))
                code_buffer = []
                in_code_block = False
            else:
                in_code_block = True
                code_buffer = []
            i += 1
            continue

        if in_code_block:
            code_buffer.append(stripped)
            i += 1
            continue

        # Skip first H1 (already in cover)
        if stripped.startswith('# ') and i < 10:
            i += 1
            continue

        # Skip metadata lines (> **Phiên bản...)
        if stripped.startswith('> '):
            i += 1
            continue

        # Skip --- separators
        if stripped == '---':
            i += 1
            continue

        # Skip TOC section
        if stripped == '## Mục Lục':
            skip_toc = True
            i += 1
            continue
        if skip_toc:
            if stripped.startswith('## ') and stripped != '## Mục Lục':
                skip_toc = False
            else:
                i += 1
                continue

        # Headings
        if stripped.startswith('### '):
            text = stripped[4:].strip()
            doc.add_heading(text, level=3)
            i += 1
            continue
        elif stripped.startswith('## '):
            text = stripped[3:].strip()
            doc.add_heading(text, level=2)
            i += 1
            continue

        # Tables
        if '|' in stripped and stripped.strip().startswith('|'):
            # Check if next line is separator
            if i + 1 < len(lines) and re.match(r'\|[\s\-:|]+\|', lines[i + 1]):
                headers, rows, end_i = parse_md_table(lines, i)
                add_table_from_rows(doc, headers, rows)
                i = end_i
                continue

        # Bullet points
        if stripped.startswith('- ') or stripped.startswith('* '):
            text = stripped[2:].strip()
            # Clean markdown bold/code
            text = re.sub(r'\*\*(.*?)\*\*', r'\1', text)
            text = re.sub(r'`(.*?)`', r'\1', text)
            p = doc.add_paragraph(text, style='List Bullet')
            p.paragraph_format.space_after = Pt(2)
            i += 1
            continue

        # Numbered list
        m = re.match(r'^(\d+)\.\s+(.*)', stripped)
        if m:
            text = m.group(2).strip()
            text = re.sub(r'\*\*(.*?)\*\*', r'\1', text)
            text = re.sub(r'`(.*?)`', r'\1', text)
            p = doc.add_paragraph(text, style='List Number')
            p.paragraph_format.space_after = Pt(2)
            i += 1
            continue

        # Indented bullet (  - )
        if stripped.startswith('  - ') or stripped.startswith('  * '):
            text = stripped.strip()[2:].strip()
            text = re.sub(r'\*\*(.*?)\*\*', r'\1', text)
            text = re.sub(r'`(.*?)`', r'\1', text)
            p = doc.add_paragraph(text, style='List Bullet 2')
            p.paragraph_format.space_after = Pt(2)
            i += 1
            continue

        # Empty lines
        if not stripped.strip():
            i += 1
            continue

        # Regular paragraph
        text = stripped.strip()
        text = re.sub(r'\*\*(.*?)\*\*', r'\1', text)
        text = re.sub(r'`(.*?)`', r'\1', text)
        text = re.sub(r'\[(.*?)\]\(.*?\)', r'\1', text)  # Remove links
        if text:
            p = doc.add_paragraph(text)
        i += 1

    # Save
    doc.save(OUTPUT_PATH)
    print(f"Đã tạo thành công: {OUTPUT_PATH}")
    print(f"Kích thước: {os.path.getsize(OUTPUT_PATH) / 1024:.0f} KB")

if __name__ == '__main__':
    convert_md_to_docx()
