import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

SEARCH_DIRS = [
    "raw_screenshots",
    os.path.expanduser("~/Downloads"),
    os.path.expanduser("~/Desktop"),
    ".",
]
OUT_DIR = "store_assets"
os.makedirs(OUT_DIR, exist_ok=True)

# Ordered so the strongest hero screens appear first on Google Play
SHOTS = [
    (
        "WhatsApp Image 2026-12-19 at 13.11.45.jpeg",
        "wedgearc_play_01_focus_dark.png",
        "See Your Time Shrink",
        "Calm visual countdown without ticking anxiety",
        (28, 30, 58),
        (12, 14, 24),
        (134, 138, 248),  # Periwinkle accent
    ),
    (
        "WhatsApp Image 2026-12-19 at 13.11.21 (1).jpeg",
        "wedgearc_play_02_routines.png",
        "Stack Micro-Steps",
        "Chain tiny warm-ups into deep work sprints",
        (79, 70, 229),
        (45, 42, 118),
        (255, 224, 178),  # Warm amber accent
    ),
    (
        "WhatsApp Image 2026-12-19 at 13.11.21 (2).jpeg",
        "wedgearc_play_03_timer_light.png",
        "Start in One Tap",
        "Quick presets & offline ambient soundscapes",
        (55, 48, 163),
        (25, 27, 56),
        (251, 191, 36),
    ),
    (
        "WhatsApp Image 2026-12-19 at 13.11.21.jpeg",
        "wedgearc_play_04_welcome.png",
        "Focus Without Guilt",
        "Radial wedge, routines & offline soundscapes",
        (17, 94, 89),
        (13, 17, 30),
        (45, 212, 191),   # Teal accent
    ),
    (
        "WhatsApp Image 2026-12-19 at 13.11.22 (1).jpeg",
        "wedgearc_play_05_stats.png",
        "Shame-Free Progress",
        "Every minute adds up — no broken streaks",
        (67, 56, 202),
        (30, 27, 75),
        (255, 167, 38),
    ),
    (
        "WhatsApp Image 2026-12-19 at 13.11.22.jpeg",
        "wedgearc_play_06_settings.png",
        "Light & Dark Themes",
        "Offline-first privacy & customizable look",
        (30, 64, 125),
        (15, 23, 42),
        (56, 189, 248),
    ),
]


def find_file(filename: str):
    for d in SEARCH_DIRS:
        path = os.path.join(d, filename)
        if os.path.exists(path):
            return path
    return None


def load_font(size: int, bold: bool = False):
    candidates = (
        [
            "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
            "/System/Library/Fonts/Helvetica.ttc",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        ]
        if bold
        else [
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/System/Library/Fonts/Helvetica.ttc",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        ]
    )
    for p in candidates:
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    return ImageFont.load_default()


def vertical_gradient(w: int, h: int, top_rgb, bottom_rgb) -> Image.Image:
    img = Image.new("RGB", (w, h), top_rgb)
    draw = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        r = int(top_rgb[0] + (bottom_rgb[0] - top_rgb[0]) * t)
        g = int(top_rgb[1] + (bottom_rgb[1] - top_rgb[1]) * t)
        b = int(top_rgb[2] + (bottom_rgb[2] - top_rgb[2]) * t)
        draw.line([(0, y), (w, y)], fill=(r, g, b))
    return img


W, H = 1080, 1920
f_head = load_font(68, bold=True)
f_sub = load_font(34, bold=False)

generated = 0
for src_name, out_name, headline, subtitle, top_rgb, bot_rgb, accent in SHOTS:
    src_path = find_file(src_name)
    if not src_path:
        print(f"MISSING: {src_name}")
        continue

    canvas = vertical_gradient(W, H, top_rgb, bot_rgb).convert("RGBA")
    draw = ImageDraw.Draw(canvas, "RGBA")

    # Soft ambient glow behind the app screen
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gdraw = ImageDraw.Draw(glow)
    gdraw.ellipse([140, 260, W - 140, 1080], fill=(*accent, 52))
    glow = glow.filter(ImageFilter.GaussianBlur(80))
    canvas = Image.alpha_composite(canvas, glow)
    draw = ImageDraw.Draw(canvas, "RGBA")

    # Headline & subtitle
    hw = draw.textbbox((0, 0), headline, font=f_head)[2]
    draw.text(((W - hw) / 2, 105), headline, font=f_head, fill=(248, 250, 252))

    sw = draw.textbbox((0, 0), subtitle, font=f_sub)[2]
    draw.text(((W - sw) / 2, 196), subtitle, font=f_sub, fill=(210, 218, 240))

    # Scale real screenshot cleanly into the frame
    shot = Image.open(src_path).convert("RGBA")
    max_w, max_h = 840, 1520
    ratio = min(max_w / shot.width, max_h / shot.height)
    nw, nh = int(shot.width * ratio), int(shot.height * ratio)
    shot = shot.resize((nw, nh), Image.Resampling.LANCZOS)

    x = (W - nw) // 2
    y = 290 + (max_h - nh) // 2

    # Soft drop shadow under screenshot
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(shadow)
    sdraw.rounded_rectangle(
        [x + 6, y + 18, x + nw - 6, y + nh + 22],
        radius=52,
        fill=(0, 0, 0, 130),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(24))
    canvas = Image.alpha_composite(canvas, shadow)
    draw = ImageDraw.Draw(canvas, "RGBA")

    # Rounded mask & subtle glass border
    mask = Image.new("L", (nw, nh), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, nw, nh], radius=48, fill=255)
    canvas.paste(shot, (x, y), mask)
    draw.rounded_rectangle(
        [x, y, x + nw, y + nh],
        radius=48,
        outline=(255, 255, 255, 70),
        width=3,
    )

    out_path = os.path.join(OUT_DIR, out_name)
    canvas.convert("RGB").save(out_path, "PNG")
    print(f"Saved {out_path} (from {src_path})")
    generated += 1

print(f"\nDone! Generated {generated}/{len(SHOTS)} Play Store screenshots in ./{OUT_DIR}/")
