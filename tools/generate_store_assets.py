import math
import os
from PIL import Image, ImageDraw, ImageFont

OUT_DIR = "store_assets"
os.makedirs(OUT_DIR, exist_ok=True)

# WedgeArc Brand Palette (Indigo / Coral / Teal / Clean Surfaces)
BG_DARK = (18, 20, 38)
BG_DARK_CARD = (28, 32, 58)
BG_INDIGO = (67, 56, 202)
BG_INDIGO_DEEP = (30, 27, 75)
ACCENT_CORAL = (255, 111, 97)
ACCENT_AMBER = (251, 191, 36)
ACCENT_TEAL = (45, 212, 191)
ACCENT_VIOLET = (139, 92, 246)
TEXT_WHITE = (248, 250, 252)
TEXT_MUTED = (165, 173, 203)
DIAL_TRACK = (45, 50, 82)
DIAL_BEZEL = (62, 68, 108)


def load_font(size: int, bold: bool = False):
    candidates = (
        [
            "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
            "/System/Library/Fonts/SFNSDisplay-Bold.otf",
            "/System/Library/Fonts/Helvetica.ttc",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
            "C:\\Windows\\Fonts\\arialbd.ttf",
        ]
        if bold
        else [
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/System/Library/Fonts/SFNSDisplay-Regular.otf",
            "/System/Library/Fonts/Helvetica.ttc",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:\\Windows\\Fonts\\arial.ttf",
        ]
    )
    for path in candidates:
        if os.path.exists(path):
            try:
                return ImageFont.truetype(path, size)
            except Exception:
                pass
    return ImageFont.load_default()


def vertical_gradient(w: int, h: int, top_rgb, bottom_rgb) -> Image.Image:
    base = Image.new("RGB", (w, h), top_rgb)
    draw = ImageDraw.Draw(base)
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(top_rgb[0] + (bottom_rgb[0] - top_rgb[0]) * t)
        g = int(top_rgb[1] + (bottom_rgb[1] - top_rgb[1]) * t)
        b = int(top_rgb[2] + (bottom_rgb[2] - top_rgb[2]) * t)
        draw.line([(0, y), (w, y)], fill=(r, g, b))
    return base


def draw_wedge_dial(
    draw: ImageDraw.ImageDraw,
    cx: float,
    cy: float,
    radius: float,
    sweep_deg: float = 240,
    wedge_color=ACCENT_CORAL,
    track_color=DIAL_TRACK,
    bezel_color=DIAL_BEZEL,
    show_ticks: bool = True,
    center_color=BG_DARK,
):
    # Outer bezel ring
    r_bezel = radius * 1.12
    draw.ellipse(
        [cx - r_bezel, cy - r_bezel, cx + r_bezel, cy + r_bezel],
        fill=bezel_color,
    )
    # Inner dial track
    draw.ellipse(
        [cx - radius, cy - radius, cx + radius, cy + radius],
        fill=track_color,
    )
    # Radial shrinking wedge (starts at 12 o'clock / -90 deg)
    draw.pieslice(
        [cx - radius * 0.94, cy - radius * 0.94, cx + radius * 0.94, cy + radius * 0.94],
        start=-90,
        end=-90 + sweep_deg,
        fill=wedge_color,
    )
    # Subtle inner highlight arc
    if show_ticks:
        for i in range(12):
            ang = math.radians(-90 + i * 30)
            r1 = radius * 0.80 if i % 3 == 0 else radius * 0.85
            r2 = radius * 0.93
            w = max(2, int(radius * (0.025 if i % 3 == 0 else 0.015)))
            draw.line(
                [
                    (cx + r1 * math.cos(ang), cy + r1 * math.sin(ang)),
                    (cx + r2 * math.cos(ang), cy + r2 * math.sin(ang)),
                ],
                fill=(255, 255, 255, 190) if i % 3 == 0 else (255, 255, 255, 110),
                width=w,
            )
    # Center cap
    r_cap = radius * 0.22
    draw.ellipse(
        [cx - r_cap, cy - r_cap, cx + r_cap, cy + r_cap],
        fill=center_color,
        outline=(255, 255, 255, 60),
        width=max(2, int(radius * 0.02)),
    )


def generate_icon():
    # 4x supersampling for crisp anti-aliased edges
    size = 512
    scale = 4
    S = size * scale
    img = vertical_gradient(S, S, (79, 70, 229), (30, 27, 75)).convert("RGBA")
    draw = ImageDraw.Draw(img, "RGBA")

    # Subtle outer halo
    halo_r = S * 0.42
    cx = cy = S / 2
    draw.ellipse(
        [cx - halo_r, cy - halo_r, cx + halo_r, cy + halo_r],
        fill=(255, 255, 255, 20),
    )

    # Bold radial wedge dial
    draw_wedge_dial(
        draw,
        cx=cx,
        cy=cy,
        radius=S * 0.34,
        sweep_deg=235,
        wedge_color=ACCENT_CORAL,
        track_color=(24, 24, 52, 235),
        bezel_color=(255, 255, 255, 38),
        show_ticks=True,
        center_color=(36, 33, 88, 255),
    )

    # Accent dot at end of wedge tip
    end_ang = math.radians(-90 + 235)
    tip_r = S * 0.34 * 0.60
    draw.ellipse(
        [
            cx + tip_r * math.cos(end_ang) - S * 0.025,
            cy + tip_r * math.sin(end_ang) - S * 0.025,
            cx + tip_r * math.cos(end_ang) + S * 0.025,
            cy + tip_r * math.sin(end_ang) + S * 0.025,
        ],
        fill=ACCENT_AMBER,
    )

    out = img.resize((size, size), Image.Resampling.LANCZOS)
    path = os.path.join(OUT_DIR, "wedgearc_icon_512.png")
    out.save(path, "PNG")
    print(f"Saved {path} ({out.size}, {out.mode})")


def generate_feature_graphic():
    W, H = 1024, 500
    img = vertical_gradient(W, H, (30, 27, 75), (15, 18, 36)).convert("RGBA")
    draw = ImageDraw.Draw(img, "RGBA")

    # Soft decorative glow circles
    draw.ellipse([-80, -120, 420, 380], fill=(79, 70, 229, 70))
    draw.ellipse([660, 120, 1140, 600], fill=(255, 111, 97, 45))

    # Left: WedgeArc radial dial emblem (kept well inside safe margins)
    draw_wedge_dial(
        draw,
        cx=245,
        cy=250,
        radius=135,
        sweep_deg=235,
        wedge_color=ACCENT_CORAL,
        track_color=(28, 32, 60, 255),
        bezel_color=(99, 102, 241, 140),
        show_ticks=True,
        center_color=(22, 24, 48, 255),
    )

    # Right: Title & subtitle
    title_font = load_font(82, bold=True)
    sub_font = load_font(30, bold=False)
    pill_font = load_font(22, bold=True)

    draw.text((435, 145), "WedgeArc", font=title_font, fill=TEXT_WHITE)
    draw.text(
        (438, 248),
        "Visual shrinking-wedge focus timer",
        font=sub_font,
        fill=TEXT_MUTED,
    )

    # Feature pills
    pills = [("Ambient Audio", ACCENT_TEAL), ("Routines", ACCENT_AMBER), ("Widget", ACCENT_VIOLET)]
    px = 438
    py = 312
    for label, dot_color in pills:
        bbox = draw.textbbox((0, 0), label, font=pill_font)
        tw = bbox[2] - bbox[0]
        pw = tw + 46
        draw.rounded_rectangle(
            [px, py, px + pw, py + 44],
            radius=22,
            fill=(255, 255, 255, 24),
            outline=(255, 255, 255, 45),
            width=2,
        )
        draw.ellipse([px + 14, py + 15, px + 28, py + 29], fill=dot_color)
        draw.text((px + 36, py + 9), label, font=pill_font, fill=TEXT_WHITE)
        px += pw + 14

    out = img.convert("RGB")  # Play Console requires NO alpha on feature graphic
    path = os.path.join(OUT_DIR, "wedgearc_feature_1024x500.png")
    out.save(path, "PNG")
    print(f"Saved {path} ({out.size}, {out.mode})")


def _base_phone_canvas(headline: str, subtitle: str, top_rgb, bottom_rgb):
    W, H = 1080, 1920
    img = vertical_gradient(W, H, top_rgb, bottom_rgb).convert("RGBA")
    draw = ImageDraw.Draw(img, "RGBA")

    f_head = load_font(68, bold=True)
    f_sub = load_font(36, bold=False)

    # Centered headline + subtitle in top safe area
    hw = draw.textbbox((0, 0), headline, font=f_head)[2]
    draw.text(((W - hw) / 2, 125), headline, font=f_head, fill=TEXT_WHITE)

    sw = draw.textbbox((0, 0), subtitle, font=f_sub)[2]
    draw.text(((W - sw) / 2, 222), subtitle, font=f_sub, fill=TEXT_MUTED)

    # Clean app surface card (no hardware device frame, compliant with Play guidelines)
    card_rect = [90, 340, W - 90, H - 110]
    draw.rounded_rectangle(
        card_rect,
        radius=56,
        fill=BG_DARK,
        outline=(255, 255, 255, 32),
        width=3,
    )
    return img, draw, card_rect


def generate_phone_screenshots():
    # 1. Visual Timer Screen
    img, draw, rect = _base_phone_canvas(
        "See Your Time Fade",
        "Calm visual countdown without ticking anxiety",
        (49, 46, 129),
        (18, 20, 38),
    )
    cx = 540
    # Task pill
    draw.rounded_rectangle([320, 440, 760, 520], radius=40, fill=BG_DARK_CARD)
    f_task = load_font(34, bold=True)
    tw = draw.textbbox((0, 0), "Deep Focus", font=f_task)[2]
    draw.text((cx - tw / 2, 461), "Deep Focus", font=f_task, fill=TEXT_WHITE)

    # Big wedge dial
    draw_wedge_dial(
        draw,
        cx=cx,
        cy=860,
        radius=270,
        sweep_deg=245,
        wedge_color=ACCENT_CORAL,
        track_color=DIAL_TRACK,
        bezel_color=(99, 102, 241, 140),
        show_ticks=True,
        center_color=BG_DARK,
    )

    # Remaining time text
    f_time = load_font(96, bold=True)
    tstr = "18:42"
    ttw = draw.textbbox((0, 0), tstr, font=f_time)[2]
    draw.text((cx - ttw / 2, 1210), tstr, font=f_time, fill=TEXT_WHITE)

    # Preset chips
    presets = [("5m", False), ("15m", False), ("25m", True), ("45m", False)]
    f_chip = load_font(32, bold=True)
    px = 215
    for label, active in presets:
        draw.rounded_rectangle(
            [px, 1365, px + 145, 1440],
            radius=38,
            fill=BG_INDIGO if active else BG_DARK_CARD,
        )
        lw = draw.textbbox((0, 0), label, font=f_chip)[2]
        draw.text((px + 72.5 - lw / 2, 1384), label, font=f_chip, fill=TEXT_WHITE)
        px += 168

    # Play/Pause button
    draw.rounded_rectangle([350, 1515, 730, 1630], radius=58, fill=ACCENT_CORAL)
    f_btn = load_font(42, bold=True)
    bw = draw.textbbox((0, 0), "Pause", font=f_btn)[2]
    draw.text((cx - bw / 2, 1548), "Pause", font=f_btn, fill=TEXT_WHITE)

    path1 = os.path.join(OUT_DIR, "wedgearc_phone_1_timer.png")
    img.convert("RGB").save(path1, "PNG")
    print(f"Saved {path1}")

    # 2. Ambient Soundscape Sheet
    img, draw, rect = _base_phone_canvas(
        "Offline Soundscapes",
        "Background audio plays even with screen off",
        (17, 94, 89),
        (18, 20, 38),
    )
    f_card_t = load_font(46, bold=True)
    f_card_s = load_font(30, bold=False)
    draw.text((170, 440), "Soundscape", font=f_card_t, fill=TEXT_WHITE)
    draw.text((170, 502), "Mix ambient sounds for deep focus", font=f_card_s, fill=TEXT_MUTED)

    tracks = [
        ("Brown Noise", "75% volume", ACCENT_CORAL, 0.75, True),
        ("Gentle Rain", "50% volume", ACCENT_TEAL, 0.50, True),
        ("Warm Hum", "0% volume", ACCENT_VIOLET, 0.0, False),
    ]
    ty = 610
    for name, vol_txt, color, ratio, on in tracks:
        draw.rounded_rectangle([155, ty, 925, ty + 270], radius=36, fill=BG_DARK_CARD)
        draw.ellipse([205, ty + 48, 275, ty + 118], fill=color if on else DIAL_TRACK)
        draw.text((305, ty + 46), name, font=load_font(38, bold=True), fill=TEXT_WHITE)
        draw.text((305, ty + 98), vol_txt, font=load_font(26), fill=TEXT_MUTED)
        # Switch
        sw_color = color if on else DIAL_TRACK
        draw.rounded_rectangle([775, ty + 58, 875, ty + 112], radius=27, fill=sw_color)
        knob_x = 848 if on else 802
        draw.ellipse([knob_x - 20, ty + 65, knob_x + 20, ty + 105], fill=TEXT_WHITE)
        # Slider bar
        draw.rounded_rectangle([205, ty + 185, 875, ty + 205], radius=10, fill=DIAL_TRACK)
        if ratio > 0:
            fill_w = int(670 * ratio)
            draw.rounded_rectangle([205, ty + 185, 205 + fill_w, ty + 205], radius=10, fill=color)
            draw.ellipse([205 + fill_w - 22, ty + 173, 205 + fill_w + 22, ty + 217], fill=TEXT_WHITE)
        ty += 320

    # Background playback pill
    draw.rounded_rectangle([180, 1605, 900, 1700], radius=48, fill=(45, 212, 191, 40), outline=ACCENT_TEAL, width=2)
    btxt = "Foreground Media Controls Included"
    btw = draw.textbbox((0, 0), btxt, font=load_font(30, bold=True))[2]
    draw.text((540 - btw / 2, 1634), btxt, font=load_font(30, bold=True), fill=ACCENT_TEAL)

    path2 = os.path.join(OUT_DIR, "wedgearc_phone_2_soundscape.png")
    img.convert("RGB").save(path2, "PNG")
    print(f"Saved {path2}")

    # 3. Micro-Step Routine Stacking
    img, draw, rect = _base_phone_canvas(
        "Stack Micro-Steps",
        "Auto-advance through focus routines",
        (124, 45, 18),
        (18, 20, 38),
    )
    draw.text((170, 440), "Routines", font=f_card_t, fill=TEXT_WHITE)
    draw.text((170, 502), "Break big tasks into calm steps", font=f_card_s, fill=TEXT_MUTED)

    routines = [
        ("Deep Work Sprint", [("Setup Desk", "2m"), ("Deep Focus", "25m"), ("Reset Break", "5m")], ACCENT_CORAL),
        ("Morning Launch", [("Hydrate", "3m"), ("Plan Top 3", "5m"), ("First Task", "15m")], ACCENT_AMBER),
    ]
    ry = 610
    for r_title, steps, accent in routines:
        draw.rounded_rectangle([155, ry, 925, ry + 480], radius=36, fill=BG_DARK_CARD)
        draw.text((205, ry + 40), r_title, font=load_font(40, bold=True), fill=TEXT_WHITE)
        sy = ry + 125
        for idx, (st_name, st_dur) in enumerate(steps):
            draw.rounded_rectangle([205, sy, 875, sy + 88], radius=22, fill=(40, 45, 78))
            draw.ellipse([235, sy + 24, 275, sy + 64], fill=accent)
            draw.text((298, sy + 24), st_name, font=load_font(32, bold=True), fill=TEXT_WHITE)
            dw = draw.textbbox((0, 0), st_dur, font=load_font(30, bold=True))[2]
            draw.text((840 - dw, sy + 26), st_dur, font=load_font(30, bold=True), fill=accent)
            sy += 108
        ry += 535

    path3 = os.path.join(OUT_DIR, "wedgearc_phone_3_routines.png")
    img.convert("RGB").save(path3, "PNG")
    print(f"Saved {path3}")

    # 4. Shame-Free Stats
    img, draw, rect = _base_phone_canvas(
        "Shame-Free Stats",
        "Every focus minute counts — no broken streaks",
        (67, 56, 202),
        (18, 20, 38),
    )
    draw.text((170, 440), "Your Focus", font=f_card_t, fill=TEXT_WHITE)
    draw.text((170, 502), "Stored locally on your device", font=f_card_s, fill=TEXT_MUTED)

    # Metric cards
    metrics = [("145m", "Total Focus", 155, ACCENT_CORAL), ("6", "Sessions", 560, ACCENT_TEAL)]
    for val, lbl, mx, color in metrics:
        draw.rounded_rectangle([mx, 610, mx + 365, 860], radius=36, fill=BG_DARK_CARD)
        draw.text((mx + 42, 665), val, font=load_font(76, bold=True), fill=color)
        draw.text((mx + 42, 770), lbl, font=load_font(32), fill=TEXT_MUTED)

    # 7-day bar chart
    draw.rounded_rectangle([155, 920, 925, 1480], radius=36, fill=BG_DARK_CARD)
    draw.text((205, 965), "Last 7 Days", font=load_font(36, bold=True), fill=TEXT_WHITE)
    bars = [("Sun", 0.3), ("Mon", 0.55), ("Tue", 0.2), ("Wed", 0.8), ("Thu", 0.65), ("Fri", 0.45), ("Today", 0.9)]
    bx = 215
    base_y = 1380
    max_h = 290
    for day, frac in bars:
        bh = int(max_h * frac)
        color = ACCENT_TEAL if day == "Today" else ACCENT_VIOLET
        draw.rounded_rectangle([bx, base_y - bh, bx + 62, base_y], radius=16, fill=color)
        lw = draw.textbbox((0, 0), day, font=load_font(22))[2]
        draw.text((bx + 31 - lw / 2, base_y + 20), day, font=load_font(22), fill=TEXT_MUTED)
        bx += 96

    # Encouragement card
    draw.rounded_rectangle([155, 1545, 925, 1695], radius=32, fill=(45, 212, 191, 30))
    msg = "Resume anytime at your own pace"
    mw = draw.textbbox((0, 0), msg, font=load_font(32, bold=True))[2]
    draw.text((540 - mw / 2, 1600), msg, font=load_font(32, bold=True), fill=ACCENT_TEAL)

    path4 = os.path.join(OUT_DIR, "wedgearc_phone_4_stats.png")
    img.convert("RGB").save(path4, "PNG")
    print(f"Saved {path4}")


if __name__ == "__main__":
    generate_icon()
    generate_feature_graphic()
    generate_phone_screenshots()
    print("\nAll WedgeArc Play Store assets generated in ./store_assets/")
