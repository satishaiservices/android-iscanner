#!/usr/bin/env python3
"""
Generates the illustrated multi-page offline User_Manual.pdf for iScanner v1.0.0.
Uses ReportLab when installed (e.g., inside GitHub Actions CI) and includes a
zero-dependency pure-Python PDF 1.4 vector fallback for minimal environments.
"""

from __future__ import annotations

import argparse
from pathlib import Path
from typing import Iterable

PAGE_W = 595.27  # A4 width in points
PAGE_H = 841.89  # A4 height in points

# Coffee theme palette
ESPRESSO_BG = "#18110D"
DARK_COFFEE = "#261B14"
COFFEE_PRIMARY = "#5C341E"
COFFEE_GOLD = "#DFB48C"
LATTE_BG = "#FAF4EE"
LATTE_SURFACE = "#EFE4D8"
LATTE_SURFACE_VAR = "#E5D5C4"
OUTLINE_TAN = "#CBB6A2"
INK_DARK = "#23150D"
ACCENT_GREEN = "#2E7D32"


def generate_with_reportlab(output_path: Path) -> None:
    from reportlab.lib import colors
    from reportlab.lib.pagesizes import A4
    from reportlab.pdfgen import canvas

    c = canvas.Canvas(str(output_path), pagesize=A4)
    c.setTitle("iScanner v1.0.0 User Manual")
    c.setAuthor("Satish Yadav")
    c.setSubject("Offline Document, ID Card & PDF Scanner User Manual")

    def hex_c(value: str):
        return colors.HexColor(value)

    def draw_wrapped(
        x: float,
        y: float,
        text: str,
        max_chars: int = 86,
        font: str = "Helvetica",
        size: float = 10.0,
        leading: float = 14.0,
        color_hex: str = INK_DARK,
    ) -> float:
        c.setFont(font, size)
        c.setFillColor(hex_c(color_hex))
        words = text.split()
        line = ""
        curr_y = y
        for w in words:
            candidate = f"{line} {w}".strip()
            if len(candidate) <= max_chars:
                line = candidate
            else:
                c.drawString(x, curr_y, line)
                curr_y -= leading
                line = w
        if line:
            c.drawString(x, curr_y, line)
            curr_y -= leading
        return curr_y

    def draw_header(title: str, subtitle: str) -> None:
        c.setFillColor(hex_c(DARK_COFFEE))
        c.rect(0, PAGE_H - 94, PAGE_W, 94, stroke=0, fill=1)
        c.setFillColor(hex_c(COFFEE_GOLD))
        c.rect(0, PAGE_H - 98, PAGE_W, 4, stroke=0, fill=1)
        c.setFillColor(hex_c(LATTE_BG))
        c.setFont("Helvetica-Bold", 20)
        c.drawString(40, PAGE_H - 46, title)
        c.setFillColor(hex_c(COFFEE_GOLD))
        c.setFont("Helvetica", 10.5)
        c.drawString(40, PAGE_H - 70, subtitle)

    def draw_footer(page_num: int, total_pages: int) -> None:
        c.setStrokeColor(hex_c(OUTLINE_TAN))
        c.setLineWidth(0.8)
        c.line(40, 44, PAGE_W - 40, 44)
        c.setFillColor(hex_c(COFFEE_PRIMARY))
        c.setFont("Helvetica", 9)
        c.drawString(40, 28, "iScanner v1.0.0  |  100% Air-Gapped Offline Scanner  |  www.satishyadav.in")
        c.drawRightString(PAGE_W - 40, 28, f"Page {page_num} of {total_pages}")

    def draw_section_card(x: float, y_top: float, w: float, h: float, heading: str) -> float:
        c.setFillColor(hex_c(LATTE_SURFACE))
        c.setStrokeColor(hex_c(OUTLINE_TAN))
        c.setLineWidth(1.0)
        c.roundRect(x, y_top - h, w, h, 10, stroke=1, fill=1)
        c.setFillColor(hex_c(COFFEE_PRIMARY))
        c.setFont("Helvetica-Bold", 12)
        c.drawString(x + 14, y_top - 22, heading)
        return y_top - 40

    def draw_bullets(x: float, y: float, bullets: Iterable[str], max_chars: int = 80) -> float:
        curr_y = y
        for item in bullets:
            c.setFillColor(hex_c(COFFEE_PRIMARY))
            c.setFont("Helvetica-Bold", 10)
            c.drawString(x, curr_y, "-")
            curr_y = draw_wrapped(
                x + 12,
                curr_y,
                item,
                max_chars=max_chars,
                font="Helvetica",
                size=9.8,
                leading=13.5,
            )
            curr_y -= 2
        return curr_y

    total_pages = 7

    # ------------------------------------------------------------------
    # PAGE 1: Cover Page
    # ------------------------------------------------------------------
    c.setFillColor(hex_c(ESPRESSO_BG))
    c.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)

    c.setFillColor(hex_c(DARK_COFFEE))
    c.roundRect(36, 72, PAGE_W - 72, PAGE_H - 144, 18, stroke=0, fill=1)
    c.setStrokeColor(hex_c(COFFEE_GOLD))
    c.setLineWidth(1.5)
    c.roundRect(36, 72, PAGE_W - 72, PAGE_H - 144, 18, stroke=1, fill=0)

    # Geometric Viewfinder Emblem Illustration
    cx, cy = PAGE_W / 2.0, PAGE_H - 220
    c.setStrokeColor(hex_c(COFFEE_GOLD))
    c.setLineWidth(4)
    # 4 viewfinder corners
    corner_r = 62
    arm = 20
    for dx, dy in [(-1, 1), (1, 1), (1, -1), (-1, -1)]:
        px, py = cx + dx * corner_r, cy + dy * corner_r
        c.line(px, py, px - dx * arm, py)
        c.line(px, py, px, py - dy * arm)

    # Crisp Latte document inside emblem
    c.setFillColor(hex_c(LATTE_BG))
    c.roundRect(cx - 34, cy - 44, 68, 88, 6, stroke=0, fill=1)
    c.setFillColor(hex_c(COFFEE_PRIMARY))
    c.rect(cx - 22, cy + 20, 32, 5, stroke=0, fill=1)
    c.setFillColor(hex_c(OUTLINE_TAN))
    c.rect(cx - 22, cy + 8, 44, 4, stroke=0, fill=1)
    c.rect(cx - 22, cy - 16, 44, 4, stroke=0, fill=1)
    c.rect(cx - 22, cy - 28, 30, 4, stroke=0, fill=1)
    # Golden laser beam
    c.setStrokeColor(hex_c(COFFEE_GOLD))
    c.setLineWidth(3)
    c.line(cx - 52, cy - 2, cx + 52, cy - 2)

    c.setFillColor(hex_c(LATTE_BG))
    c.setFont("Helvetica-Bold", 32)
    c.drawCentredString(cx, PAGE_H - 345, "iScanner v1.0.0")

    c.setFillColor(hex_c(COFFEE_GOLD))
    c.setFont("Helvetica-Bold", 14)
    c.drawCentredString(cx, PAGE_H - 374, "Offline Document, ID Card & PDF Scanner User Manual")

    # Author & Air-gapped badge
    c.setFillColor(hex_c(LATTE_SURFACE))
    c.roundRect(80, PAGE_H - 442, PAGE_W - 160, 42, 10, stroke=0, fill=1)
    c.setFillColor(hex_c(INK_DARK))
    c.setFont("Helvetica-Bold", 11)
    c.drawCentredString(cx, PAGE_H - 418, "Authored by Satish Yadav  |  www.satishyadav.in")
    c.setFont("Helvetica", 9.5)
    c.setFillColor(hex_c(COFFEE_PRIMARY))
    c.drawCentredString(cx, PAGE_H - 434, "100% Native Kotlin & Jetpack Compose  •  Zero Internet Permissions  •  Android 10-16")

    # Table of Contents card on Cover
    c.setFillColor(hex_c("#201610"))
    c.setStrokeColor(hex_c("#523E30"))
    c.roundRect(72, 118, PAGE_W - 144, 240, 12, stroke=1, fill=1)
    c.setFillColor(hex_c(COFFEE_GOLD))
    c.setFont("Helvetica-Bold", 12)
    c.drawString(92, 334, "Inside This User Manual")

    toc = [
        ("Page 2", "Getting Started & Home Screen (S1): Search, Themes & Import"),
        ("Page 3", "Smart Camera Scanning Modes (S2): Leveler, Auto-Capture & ID/Passport"),
        ("Page 4", "Border Adjustment & Filter Studio (S3 & S4): 8-Point Loupe & Presets"),
        ("Page 5", "Multi-Page Workspace, E-Signatures, OCR & Printing (S5)"),
        ("Page 6", "Compression Tiers, AES Password Protection & Sharing (S6)"),
        ("Page 7", "Air-Gapped Privacy Architecture & Developer Contact Information"),
    ]
    ty = 306
    for pg, desc in toc:
        c.setFillColor(hex_c(COFFEE_GOLD))
        c.setFont("Helvetica-Bold", 9.8)
        c.drawString(92, ty, pg)
        c.setFillColor(hex_c(LATTE_BG))
        c.setFont("Helvetica", 9.8)
        c.drawString(144, ty, desc)
        ty -= 28

    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 2: Getting Started & Home Screen (S1)
    # ------------------------------------------------------------------
    draw_header("1. Getting Started & Home Screen (S1)", "My Docs Workspace, Real-Time OCR Search, 5-Family Themes & Media Import")

    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 162, "Home Screen (My Docs) & Instant Offline Search")
    draw_bullets(
        54,
        y,
        [
            "Top Bar Controls: Tap Home to reset search/filters and scroll to top; Search expands an inline filter bar matching document titles AND extracted offline OCR text in real time.",
            "Document Cards: Displays page thumbnail, tap-to-rename title, capture mode pill (Single, Batch, ID Card, Passport), page count badge, local folder size/date, and quick actions (Share, Rename, Delete).",
            "Two-Button Bottom Bar: Strictly two primary actions — (1) Gallery / PDF Import via Android Photo Picker or SAF ACTION_OPEN_DOCUMENT (multi-select images & PDFs), and (2) Camera Scan (S2).",
        ],
    )

    y = draw_section_card(40, PAGE_H - 294, PAGE_W - 80, 150, "Day (06:00-17:59) / Night (18:00-05:59) Auto-Scheduler")
    draw_bullets(
        54,
        y,
        [
            "Tap the Top Bar Theme Mode toggle button to cycle Auto (06:00 / 18:00), pinned Day, or pinned Night.",
            "In Auto mode, Day palettes activate at 06:00 and paired Night palettes activate at 18:00 automatically via boundary timers and OS time/timezone/date change BroadcastReceivers.",
            "Open Settings (three-dots menu) to configure Theme Color Selector, Default Scan Quality, User Manual (PDF), or About Developer.",
        ],
    )

    # 5-Family Theme Swatches Illustration
    y = draw_section_card(40, PAGE_H - 458, PAGE_W - 80, 290, "5-Family Paired Day / Night Themes (Persisted in DataStore)")
    families = [
        ("Coffee (Default)", "Latte", "#FAF4EE", "#5C341E", "Espresso", "#18110D", "#DFB48C"),
        ("Aquatic Blue", "Mist", "#F2F5F8", "#0277BD", "Abyss", "#0E151B", "#4FC3F7"),
        ("Lavender", "Lilac", "#F6F3FA", "#6A1B9A", "Velvet", "#16121E", "#CE93D8"),
        ("Emerald Sage", "Mint", "#F1F6F3", "#1B5E20", "Forest", "#0F1713", "#81C784"),
        ("Crimson Slate", "Alabaster", "#F7F3F3", "#9A1B2E", "Obsidian", "#171112", "#EF9A9A"),
    ]
    sy = y - 4
    for fam, d_name, d_bg, d_pri, n_name, n_bg, n_pri in families:
        c.setFillColor(hex_c(INK_DARK))
        c.setFont("Helvetica-Bold", 10)
        c.drawString(56, sy, fam)

        # Day pill
        c.setFillColor(hex_c(d_bg))
        c.setStrokeColor(hex_c(d_pri))
        c.roundRect(190, sy - 6, 140, 22, 6, stroke=1, fill=1)
        c.setFillColor(hex_c(d_pri))
        c.circle(204, sy + 5, 5, stroke=0, fill=1)
        c.setFont("Helvetica", 9)
        c.drawString(216, sy + 2, f"Day: {d_name}")

        # Night pill
        c.setFillColor(hex_c(n_bg))
        c.setStrokeColor(hex_c(n_pri))
        c.roundRect(346, sy - 6, 155, 22, 6, stroke=1, fill=1)
        c.setFillColor(hex_c(n_pri))
        c.circle(360, sy + 5, 5, stroke=0, fill=1)
        c.setFont("Helvetica", 9)
        c.drawString(372, sy + 2, f"Night: {n_name}")

        sy -= 44

    draw_footer(2, total_pages)
    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 3: Scanning Modes (S2)
    # ------------------------------------------------------------------
    draw_header("2. Smart Camera Scanning Modes (S2)", "CameraX Viewfinder, Gyroscope Leveler, Auto-Capture & True-Scale ID/Passport")

    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 212, "S2 Top Bar HUD Controls (Left to Right)")
    draw_bullets(
        54,
        y,
        [
            "1. Auto-Tilt Toggle: Automatically detects document skew from live quadrilateral edges and applies perspective corner initialization.",
            "2. Gyroscope Leveler: Activates a live pitch/roll bubble & crosshair overlay (SensorManager TYPE_ROTATION_VECTOR / TYPE_GRAVITY). Turns GREEN when the phone is level within +-3.5 degrees.",
            "3. Camera-with-Auto Shutter: Tracks consecutive steady frames and edge confidence, filling a green progress ring and capturing automatically once sharp and steady.",
            "4. Flash Mode: Cycles Auto -> On -> Off for consistent illumination.",
            "5. Camera Settings: Select Resolution (High 1920p / Medium 1280p / Standard 960p), toggle Rule-of-Thirds Grid lines, and toggle Capture Shutter Sound.",
        ],
    )

    y = draw_section_card(40, PAGE_H - 344, PAGE_W - 80, 148, "Capture Modes: Single, Batch, ID Card & Passport")
    draw_bullets(
        54,
        y,
        [
            "Single: Captures one page and transitions straight into S3 Border Adjustment.",
            "Batch: Captures multiple pages sequentially into a live thumbnail counter pill; tap the pill checkmark when done to review every page in S3 & S4.",
            "ID Card & Passport: Guides sequential capture ('Scan Front Side' -> 'Scan Back Side') and composites both sides onto a white A4 sheet at true 1:1 physical print scale.",
        ],
    )

    # Illustrated ID Card A4 1:1 Diagram
    y = draw_section_card(40, PAGE_H - 506, PAGE_W - 80, 240, "True-Scale A4 Layout Diagram (2480 x 3508 px at 300 DPI)")
    # Mini A4 sheet on left
    sheet_x, sheet_y, sheet_w, sheet_h = 84, PAGE_H - 724, 128, 180
    c.setFillColor(colors.white)
    c.setStrokeColor(hex_c(COFFEE_PRIMARY))
    c.setLineWidth(1.2)
    c.rect(sheet_x, sheet_y, sheet_w, sheet_h, stroke=1, fill=1)

    # Front & Back cards centered at proportional scale
    card_w, card_h = 54, 34
    cx_card = sheet_x + (sheet_w - card_w) / 2
    c.setFillColor(hex_c(LATTE_SURFACE_VAR))
    c.setStrokeColor(hex_c(COFFEE_PRIMARY))
    c.setLineWidth(0.8)
    c.rect(cx_card, sheet_y + 104, card_w, card_h, stroke=1, fill=1)
    c.rect(cx_card, sheet_y + 44, card_w, card_h, stroke=1, fill=1)
    c.setFillColor(hex_c(INK_DARK))
    c.setFont("Helvetica-Bold", 7.5)
    c.drawCentredString(cx_card + card_w / 2, sheet_y + 118, "FRONT SIDE")
    c.drawCentredString(cx_card + card_w / 2, sheet_y + 58, "BACK SIDE")

    draw_bullets(
        242,
        y - 14,
        [
            "Canvas: Pure white A4 (2480 x 3508 px at 300 DPI equivalent).",
            "ID Card (ISO ID-1): Scaled to 1011 x 638 px (85.6 x 54.0 mm) with crisp 1dp hairline border.",
            "Passport: Scaled to 1476 x 1039 px (125 x 88 mm) centered vertically.",
            "Never stretched to fill the page — prints at exact 1:1 physical card size.",
        ],
        max_chars=52,
    )

    draw_footer(3, total_pages)
    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 4: Border Adjustment & Filters (S3 & S4)
    # ------------------------------------------------------------------
    draw_header("3. Border Adjustment & Filter Studio (S3 & S4)", "8-Point Precision Handles, 2.5x Magnifying Loupe & Real-Time Filter Pipeline")

    # Left diagram: 8-point crop + 2.5x loupe
    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 270, "S3 Border Adjustment: 8-Point Handles & 2.5x Magnifying Loupe")
    box_x, box_y, box_w, box_h = 62, PAGE_H - 365, 146, 195
    c.setFillColor(hex_c("#261B14"))
    c.roundRect(box_x, box_y, box_w, box_h, 8, stroke=0, fill=1)

    # Green quad inside
    pts = [(box_x + 24, box_y + 165), (box_x + 126, box_y + 155), (box_x + 132, box_y + 28), (box_x + 18, box_y + 34)]
    c.setStrokeColor(hex_c(ACCENT_GREEN))
    c.setLineWidth(2)
    for i in range(4):
        x1, y1 = pts[i]
        x2, y2 = pts[(i + 1) % 4]
        c.line(x1, y1, x2, y2)
        c.setFillColor(hex_c(ACCENT_GREEN))
        c.circle(x1, y1, 4.5, stroke=0, fill=1)
        c.setFillColor(colors.white)
        c.circle((x1 + x2) / 2, (y1 + y2) / 2, 3.2, stroke=1, fill=1)

    # 2.5x circular loupe near top-right corner
    lx, ly = box_x + 114, box_y + 178
    c.setFillColor(hex_c(LATTE_BG))
    c.setStrokeColor(hex_c(COFFEE_GOLD))
    c.setLineWidth(2.2)
    c.circle(lx, ly, 22, stroke=1, fill=1)
    c.setStrokeColor(hex_c(ACCENT_GREEN))
    c.setLineWidth(1.2)
    c.line(lx - 10, ly, lx + 10, ly)
    c.line(lx, ly - 10, lx, ly + 10)
    c.setFillColor(hex_c(COFFEE_PRIMARY))
    c.setFont("Helvetica-Bold", 7)
    c.drawCentredString(lx, ly - 16, "2.5x")

    draw_bullets(
        232,
        y - 4,
        [
            "Automatic Sobel edge detection locates all 4 corners, falling back cleanly to a 6% inset rectangle on low-contrast shots.",
            "Drag any of the 4 corner handles or 4 edge midpoint handles. A 2.5x circular magnifying loupe appears near your finger for millimeter accuracy.",
            "Bottom Bar: Toggle Auto-Detect / Full-Frame, Rotate Left (-90 deg), Rotate Right (+90 deg), Confirm (green tick -> S4), or Retake (-> S2).",
        ],
        max_chars=52,
    )

    y = draw_section_card(40, PAGE_H - 404, PAGE_W - 80, 320, "S4 Enhancement & Filter Studio (Live Zoomable Preview)")
    draw_bullets(
        54,
        y,
        [
            "Original: Unaltered perspective-cropped image with natural colors.",
            "Photo: Gentle 2%-98% auto-contrast stretch, warm balance, and subtle sharpening for photographs and glossy cards.",
            "Docs: Adaptive local illumination flattening removes uneven shadows/gradients so paper turns clean white while text remains crisp.",
            "Clear: High-contrast document S-curve + unsharp mask + background noise suppression for faint receipts and handwritten notes.",
            "Black & White / Color Toggle: Orthogonal modifier combinable with ANY of the 4 presets above for crisp monochrome output.",
            "Zoom & Pan: Pinch-to-zoom (1x-4x) and double-tap to reset. Tap Crop to return to S3 without losing progress, rotate +-90 deg, or Confirm to save into Room & open S5.",
        ],
    )

    draw_footer(4, total_pages)
    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 5: Multi-Page Editing, Signatures & OCR (S5)
    # ------------------------------------------------------------------
    draw_header("4. Multi-Page Review, Signatures & OCR (S5)", "Page Ordering, Appending Pages, Bezier E-Signatures, Offline OCR & Printing")

    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 178, "Document Workspace & Page Management")
    draw_bullets(
        54,
        y,
        [
            "Tap-to-Rename Title: New scans are auto-named Document01, Document02, etc. Tap the Top Bar title anytime to rename immediately.",
            "Page Pager & Thumbnail Strip: Swipe through pages with pinch-to-zoom. Use the thumbnail strip controls to reorder pages or delete individual pages.",
            "Append Extra Pages: Tap the Bottom Bar Camera / Add Page button to scan new pages (S2) or import photos/PDFs and append them to the current document.",
            "Quick PDF Button: Tap 'PDF' in the Top Bar to jump directly to S6 pre-configured for PDF export.",
        ],
    )

    y = draw_section_card(40, PAGE_H - 310, PAGE_W - 80, 166, "Bezier E-Signatures & Bundled Offline OCR")
    draw_bullets(
        54,
        y,
        [
            "E-Signature Pad: Draw smooth quadratic Bezier signatures with custom ink colors, save them locally in iscanner.db (signatures table), and drag or resize them onto any page.",
            "Offline OCR Text Extraction: Powered by bundled Google ML Kit Text Recognition (com.google.mlkit:text-recognition) with zero internet calls.",
            "Instant Search & Copy: Extracted OCR text is indexed automatically for S1 search and can be viewed or copied to clipboard from S5 ('OCR' button or menu -> View OCR Text).",
        ],
    )

    y = draw_section_card(40, PAGE_H - 490, PAGE_W - 80, 210, "S5 Overflow Menu & Printing")
    draw_bullets(
        54,
        y,
        [
            "Print: Sends multi-page rendered bitmaps directly to Android PrintManager for local Wi-Fi, USB, or Save-as-PDF printing.",
            "Save to Gallery: Writes high-quality JPEGs into Pictures/iScanner/<DocumentTitle>/ via MediaStore (zero storage permissions required).",
            "Save to Storage: Opens Android Storage Access Framework (ACTION_CREATE_DOCUMENT) to write to any user-chosen folder.",
            "Select Default Format: Choose PDF or JPEG as your preferred export format on S6.",
            "Share: Opens S6 Final Quality & Share Screen.",
        ],
    )

    draw_footer(5, total_pages)
    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 6: Compression Tiers, Password Protection & Sharing (S6)
    # ------------------------------------------------------------------
    draw_header("5. Quality Tiers, Encryption & Sharing (S6)", "3-Tier Compression Presets, AES-128/256 PDF Encryption & Offline Sharing")

    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 175, "Format Selection & Optional AES PDF Password Protection")
    draw_bullets(
        54,
        y,
        [
            "PDF Format: Generates multi-page PDF documents via android.graphics.pdf.PdfDocument.",
            "PDF Password Protection: Toggle password protection ON and choose AES-128 or AES-256 encryption (powered offline by pdfbox-android 2.0.27.0).",
            "JPG Format: Exports a single JPEG image (1 page), a bundled multi-page .zip archive, or individual images directly to your device Gallery.",
            "Top Bar Home & Rename: Jump straight back to S1 'My Docs' or tap the filename to rename before sharing.",
        ],
    )

    # 3-Tier Quality Table Card
    y = draw_section_card(40, PAGE_H - 308, PAGE_W - 80, 236, "3-Tier Quality & Compression Matrix (Live KB / MB Estimates)")
    headers = ["Quality Tier", "DPI Equivalent", "Max Width", "JPEG Quality", "Best Use Case"]
    col_x = [56, 152, 242, 326, 412]
    c.setFillColor(hex_c(DARK_COFFEE))
    c.rect(52, y - 6, PAGE_W - 104, 24, stroke=0, fill=1)
    c.setFillColor(hex_c(COFFEE_GOLD))
    c.setFont("Helvetica-Bold", 9.5)
    for hx, htext in zip(col_x, headers):
        c.drawString(hx, y + 2, htext)

    rows = [
        ("Lower", "100 DPI", "1000 px", "45%", "Smallest file size / quick sharing"),
        ("Moderate", "180 DPI", "1650 px", "75%", "Balanced clarity & compact size"),
        ("Actual", "300 DPI", "2480 px", "95%", "Archival print & maximum detail"),
    ]
    ry = y - 30
    for idx, row in enumerate(rows):
        bg = LATTE_BG if idx % 2 == 0 else LATTE_SURFACE_VAR
        c.setFillColor(hex_c(bg))
        c.rect(52, ry - 6, PAGE_W - 104, 26, stroke=0, fill=1)
        c.setFillColor(hex_c(INK_DARK))
        for j, cell in enumerate(row):
            c.setFont("Helvetica-Bold" if j == 0 else "Helvetica", 9.2)
            c.drawString(col_x[j], ry + 3, cell)
        ry -= 30

    draw_wrapped(
        56,
        ry - 14,
        "Note: Screen S6 computes and displays live estimated output sizes in KB/MB across all three tiers before you export.",
        max_chars=82,
        font="Helvetica-Oblique",
        size=9.2,
        color_hex=COFFEE_PRIMARY,
    )

    y = draw_section_card(40, PAGE_H - 558, PAGE_W - 80, 145, "Offline Sharing & Device Saving")
    draw_bullets(
        54,
        y,
        [
            "Share File: Launches Android Intent.ACTION_SEND using private FileProvider (in.satishyadav.iscanner.fileprovider) scoped strictly to cache/exports/.",
            "Save to Device: Writes directly to user-selected Downloads/Documents via SAF ACTION_CREATE_DOCUMENT or saves JPEGs to Pictures/iScanner/.",
            "Bottom Bar: Displays iScanner branding and the 'i' button to open AboutDialog.",
        ],
    )

    draw_footer(6, total_pages)
    c.showPage()

    # ------------------------------------------------------------------
    # PAGE 7: Privacy, Offline Security & Developer Contact
    # ------------------------------------------------------------------
    draw_header("6. Air-Gapped Security & Developer Contact", "Zero Network Permissions, Strict Backup Guardrails & Attribution")

    y = draw_section_card(40, PAGE_H - 118, PAGE_W - 80, 206, "100% Air-Gapped Offline Security Guarantees")
    draw_bullets(
        54,
        y,
        [
            "Single Runtime Permission: Declares ONLY android.permission.CAMERA in AndroidManifest.xml.",
            "Zero Network Access: Explicitly strips INTERNET and ACCESS_NETWORK_STATE via tools:node='remove'; contains zero HTTP clients, cloud SDKs, or telemetry/analytics.",
            "Zero Broad Storage Permissions: Relies exclusively on Android Photo Picker, MediaStore (API 29+ scoped), and Storage Access Framework (SAF).",
            "No Cloud Backups: Sets android:allowBackup='false' with strict data_extraction_rules.xml and backup_rules.xml exclusions.",
            "Atomic Cleanup: Deleting a document in Room (iscanner.db, SQLite WAL) atomically cascades page deletion and deletes internal filesDir/scans/<documentId>/ bitmaps.",
        ],
    )

    y = draw_section_card(40, PAGE_H - 338, PAGE_W - 80, 210, "Developer Attribution — Satish Yadav")
    attrib = (
        "This Free Application is Created by \"Satish Yadav\", A Computer Science Engineer with "
        "Engineering and Master's Degrees in Computer Science Engineering and Information Technology "
        "and various Global Tech Certifications like A+, N+, Linux,+ CCNA, JS, CSS, C++, Python, "
        "SEO, AI/ML, AI Development, AI Tools, etc. Professionally, a Software Development Engineer "
        "and A Creative Freelancer with around 14+ years of experience in Tech Fields like Hardware "
        "Administration, Advanced Network Engineering, Web Development, Software Development, Cloud "
        "Infrastructure and AI/ML, and have worked with different startups and various global brand "
        "names like \"Taboola and MSN\""
    )
    draw_wrapped(56, y, attrib, max_chars=82, font="Helvetica", size=10, leading=14.5)

    y = draw_section_card(40, PAGE_H - 562, PAGE_W - 80, 178, "Developer Contact Information")
    contacts = [
        ("Email", "hello@satishyadav.in  (mailto:hello@satishyadav.in)"),
        ("Website", "https://www.satishyadav.in"),
        ("Phone / WhatsApp", "+91-973-833-0729 (India)  |  https://wa.me/919738330729"),
        ("LinkedIn", "https://www.linkedin.com/in/satish-yadav-69133317a/"),
    ]
    cy = y
    for label, val in contacts:
        c.setFillColor(hex_c(COFFEE_PRIMARY))
        c.setFont("Helvetica-Bold", 10)
        c.drawString(56, cy, f"{label}:")
        c.setFillColor(hex_c(INK_DARK))
        c.setFont("Helvetica", 10)
        c.drawString(164, cy, val)
        cy -= 26

    draw_footer(7, total_pages)
    c.showPage()
    c.save()


def _pdf_escape(text: str) -> str:
    return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")


def _wrap_ascii(text: str, width: int = 84) -> list[str]:
    words = text.split()
    lines: list[str] = []
    curr = ""
    for w in words:
        cand = f"{curr} {w}".strip()
        if len(cand) <= width:
            curr = cand
        else:
            lines.append(curr)
            curr = w
    if curr:
        lines.append(curr)
    return lines


def generate_pure_python_fallback(output_path: Path) -> None:
    """Zero-dependency pure-Python PDF 1.4 generator matching the 7-page structure."""
    pages: list[bytes] = []

    def add_page(title: str, subtitle: str, sections: list[tuple[str, list[str]]], page_num: int) -> None:
        cmds: list[str] = []
        cmds.append("0.149 0.106 0.078 rg 0 742 595 100 re f")
        cmds.append("0.875 0.706 0.549 rg 0 738 595 4 re f")
        cmds.append(f"BT /F2 19 Tf 0.980 0.957 0.933 rg 40 794 Td ({_pdf_escape(title)}) Tj ET")
        cmds.append(f"BT /F1 10.5 Tf 0.875 0.706 0.549 rg 40 768 Td ({_pdf_escape(subtitle)}) Tj ET")

        y = 706
        for heading, bullets in sections:
            cmds.append(f"BT /F2 12 Tf 0.361 0.204 0.118 rg 40 {y} Td ({_pdf_escape(heading)}) Tj ET")
            y -= 18
            for bullet in bullets:
                for idx, wrapped in enumerate(_wrap_ascii(bullet, 82)):
                    prefix = "- " if idx == 0 else "  "
                    cmds.append(f"BT /F1 9.8 Tf 0.137 0.082 0.051 rg 48 {y} Td ({_pdf_escape(prefix + wrapped)}) Tj ET")
                    y -= 13
                y -= 2
            y -= 10

        cmds.append("0.796 0.714 0.635 RG 0.8 w 40 44 m 555 44 l S")
        cmds.append("BT /F1 9 Tf 0.361 0.204 0.118 rg 40 28 Td (iScanner v1.0.0 - www.satishyadav.in) Tj ET")
        cmds.append(f"BT /F1 9 Tf 0.361 0.204 0.118 rg 500 28 Td (Page {page_num} of 7) Tj ET")
        pages.append(("\n".join(cmds) + "\n").encode("latin-1", errors="replace"))

    add_page(
        "iScanner v1.0.0 User Manual",
        "Offline Document, ID Card & PDF Scanner | Satish Yadav (www.satishyadav.in)",
        [
            ("Welcome to iScanner", [
                "100% Native Kotlin & Jetpack Compose offline document scanner for Android 10-16.",
                "Authored by Satish Yadav (www.satishyadav.in) with zero network permissions and zero ads.",
            ]),
            ("Manual Contents", [
                "Page 2: Getting Started & Home Screen (S1) - Search, 5 Themes & Import",
                "Page 3: Scanning Modes (S2) - Auto-Tilt, Leveler, Auto-Capture & ID/Passport A4",
                "Page 4: Border Adjustment & Filters (S3 & S4) - 8-Point Loupe & Filter Presets",
                "Page 5: Multi-Page Editing, E-Signatures, OCR & Printing (S5)",
                "Page 6: Compression Tiers, AES Password Protection & Sharing (S6)",
                "Page 7: Privacy, Offline Security & Developer Contact Information",
            ]),
        ],
        1,
    )
    add_page(
        "1. Getting Started & Home Screen (S1)",
        "My Docs Search, Day/Night Auto-Scheduler, 5 Themes & Media Import",
        [
            ("My Docs & Search", [
                "Tap Home to reset search and scroll to top; Search filters documents by title and offline OCR text.",
                "Bottom Bar has two primary actions: Photo/PDF Import (Photo Picker / SAF) and Camera Scan (S2).",
            ]),
            ("Day / Night Auto-Scheduler & 5 Preloaded Themes", [
                "Auto mode switches to Day at 06:00-17:59 and Night at 18:00-05:59 (or pin Day/Night).",
                "Coffee (Latte/Espresso), Aquatic Blue (Mist/Abyss), Lavender (Lilac/Velvet), Emerald Sage (Mint/Forest), Crimson Slate (Alabaster/Obsidian).",
            ]),
        ],
        2,
    )
    add_page(
        "2. Smart Camera Scanning Modes (S2)",
        "Auto-Tilt, Gyroscope Leveler, Auto-Capture, Flash & ID/Passport A4",
        [
            ("CameraX HUD & Top Bar Controls", [
                "Auto-Tilt detects skew; Leveler bubble & crosshair turn green when level (+-3.5 deg).",
                "Camera-with-Auto captures when sharp and steady; Flash cycles Auto/On/Off; Settings sets resolution (High/Medium/Standard), grid lines, and sound.",
            ]),
            ("Single, Batch, ID Card & Passport Modes", [
                "Batch mode captures multiple pages with a live thumbnail counter pill.",
                "ID Card & Passport capture Front Side then Back Side and compose both onto a 2480x3508 white A4 sheet at 1:1 physical card dimensions with 1dp hairline borders.",
            ]),
        ],
        3,
    )
    add_page(
        "3. Border Adjustment & Filters (S3 & S4)",
        "8-Point Corner/Edge Handles, 2.5x Loupe & Enhancement Presets",
        [
            ("Border Adjustment (S3)", [
                "Drag 4 corner handles or 4 edge midpoint handles with a 2.5x circular magnifying loupe near your finger.",
                "Toggle Auto-Detect (6% inset fallback on low contrast) vs Full-Frame, rotate -90/+90 deg, Confirm (-> S4), or Retake (-> S2).",
            ]),
            ("Enhancement & Filter Studio (S4)", [
                "Live zoomable/pannable preview across Original, Photo, Docs (local shadow flattening), Clear (unsharp + noise suppression), and Black & White / Color toggle.",
            ]),
        ],
        4,
    )
    add_page(
        "4. Multi-Page Editing, Signatures & OCR (S5)",
        "Tap-to-Rename, Appending Pages, E-Signatures, OCR & Printing",
        [
            ("Multi-Page Workspace", [
                "Tap default Document01/DocumentXX title to rename; swipe HorizontalPager or reorder/delete pages in thumbnail strip.",
                "Append extra pages from S2 Camera or Gallery/PDF import directly into the same document.",
            ]),
            ("E-Signatures, Offline OCR & Printing", [
                "Draw smooth Bezier signatures, save in SQLite, and drag/resize onto any page.",
                "Copy offline ML Kit OCR text or print directly via Android PrintManager.",
            ]),
        ],
        5,
    )
    add_page(
        "5. Quality Tiers, Encryption & Sharing (S6)",
        "Lower / Moderate / Actual Compression, AES-128/256 & FileProvider",
        [
            ("PDF & JPG Export Tiers", [
                "Lower (Compressed): 100 DPI equiv, max 1000px, JPEG 45% (lowest file size).",
                "Moderate (Balanced): 180 DPI equiv, max 1650px, JPEG 75%.",
                "Actual (High-Res): 300 DPI equiv, max 2480px, JPEG 95% (maximum clarity).",
            ]),
            ("Password Protection & Offline Sharing", [
                "Optional AES-128 / AES-256 PDF password protection via pdfbox-android 2.0.27.0.",
                "Share File via private FileProvider (in.satishyadav.iscanner.fileprovider) or Save to Device via SAF / MediaStore Gallery.",
            ]),
        ],
        6,
    )
    add_page(
        "6. Privacy, Security & Developer Contact",
        "100% Air-Gapped Security & Attribution",
        [
            ("Air-Gapped Security", [
                "Declares ONLY android.permission.CAMERA; zero INTERNET or ACCESS_NETWORK_STATE permissions.",
                "allowBackup=false with strict data_extraction_rules.xml and backup_rules.xml; atomic cascading deletion cleans filesDir/scans/<documentId>/.",
            ]),
            ("Developer Contact - Satish Yadav", [
                "Email: hello@satishyadav.in  |  Website: https://www.satishyadav.in",
                "Phone / WhatsApp: +91-973-833-0729 (India)  |  LinkedIn: https://www.linkedin.com/in/satish-yadav-69133317a/",
            ]),
        ],
        7,
    )

    objects: list[bytes] = []
    page_ids = [5 + i * 2 for i in range(len(pages))]
    kids = " ".join(f"{pid} 0 R" for pid in page_ids)
    objects.append(b"<< /Type /Catalog /Pages 2 0 R >>")
    objects.append(f"<< /Type /Pages /Kids [{kids}] /Count {len(pages)} >>".encode("ascii"))
    objects.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
    objects.append(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")

    for i, stream in enumerate(pages):
        cid = page_ids[i] + 1
        objects.append(
            f"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
            f"/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents {cid} 0 R >>".encode("ascii")
        )
        objects.append(f"<< /Length {len(stream)} >>\nstream\n".encode("ascii") + stream + b"endstream")

    out = bytearray(b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n")
    offsets = [0]
    for idx, body in enumerate(objects, start=1):
        offsets.append(len(out))
        out.extend(f"{idx} 0 obj\n".encode("ascii"))
        out.extend(body)
        out.extend(b"\nendobj\n")

    xref_pos = len(out)
    out.extend(f"xref\n0 {len(objects) + 1}\n0000000000 65535 f \n".encode("ascii"))
    for off in offsets[1:]:
        out.extend(f"{off:010d} 00000 n \n".encode("ascii"))
    out.extend(f"trailer\n<< /Size {len(objects) + 1} /Root 1 0 R >>\nstartxref\n{xref_pos}\n%%EOF\n".encode("ascii"))
    output_path.write_bytes(out)


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate iScanner User_Manual.pdf")
    parser.add_argument(
        "--output",
        type=Path,
        default=Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "User_Manual.pdf",
        help="Destination PDF path",
    )
    parser.add_argument(
        "--require-reportlab",
        action="store_true",
        help="Fail if reportlab is not installed (used in CI)",
    )
    args = parser.parse_args()
    args.output.parent.mkdir(parents=True, exist_ok=True)

    try:
        generate_with_reportlab(args.output)
        engine = "reportlab"
    except ImportError:
        if args.require_reportlab:
            raise
        generate_pure_python_fallback(args.output)
        engine = "pure-python-fallback"

    print(f"Generated {args.output} ({args.output.stat().st_size} bytes) using {engine}")


if __name__ == "__main__":
    main()
