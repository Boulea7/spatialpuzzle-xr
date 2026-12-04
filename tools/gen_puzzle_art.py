#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generate the 14 ORIGINAL built-in puzzle pictures for SpatialPuzzle.

Every bundled picture is an original procedural illustration drawn with Pillow
primitives by THIS committed script (no third-party image assets, no IP). The
14 scenes are chosen so that every region of the square canvas carries distinct
content, which makes the jigsaw playable: each 3x3 / 4x4 / 5x5 piece shows a
recognisable fragment rather than a repeatable texture.

Scenes (ids are the stable gallery ids shared with tools/build_gallery.py and
the Kotlin i18n table):

    sunset-mountains   日落群山      Sunset Mountains
    night-city         夜城灯火      Night City
    ocean-lighthouse   海港灯塔      Lighthouse Bay
    forest-fox         林间狐狸      Forest Fox
    desert-cactus      沙漠星夜      Desert Cactus
    space-planets      星际行星      Planet Voyage
    mandala            几何曼陀罗    Geometric Mandala
    koi-pond           锦鲤池塘      Koi Pond
    balloons           热气球田野    Balloon Fields
    snow-cabin         雪夜小屋      Snow Cabin
    color-field        抽象色场      Colour Field
    flower-meadow      繁花野地      Flower Meadow
    ginger-cat         橘猫          Ginger Cat
    little-robot       小机器人      Little Robot

Reproducibility: each scene uses its own deterministic ``random.Random`` stream
seeded from :data:`SEED_BASE` plus a stable per-scene index; running the script
twice yields the same JPEG bytes (Pillow JPEG encoding is deterministic for
fixed input/quality). Run with any Python 3 that has Pillow installed
(``python3 -m pip install pillow`` or ``uv run --with pillow``):

    python3 tools/gen_puzzle_art.py

The script contains no machine-specific absolute paths; the repository root is
derived from this file's location. Outputs are 1536x1536 JPEGs written into
``app/src/main/assets/gallery/<id>.jpg``; ``tools/build_gallery.py`` then runs
the shared center-crop/resize/q85 normalization and writes gallery.json.

All artwork is original to this project and released under MIT together with
the product code (see ASSET_CREDITS.md).
"""

from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

SIZE = 1536
SEED_BASE = 20261204
JPEG_QUALITY = 92

# Stable catalog order; the integer index feeds each scene's RNG seed so the
# art is deterministic and independent of dict iteration order.
SCENE_IDS: list[str] = [
    "sunset-mountains",
    "night-city",
    "ocean-lighthouse",
    "forest-fox",
    "desert-cactus",
    "space-planets",
    "mandala",
    "koi-pond",
    "balloons",
    "snow-cabin",
    "color-field",
    "flower-meadow",
    "ginger-cat",
    "little-robot",
]

SCENE_FNS: dict[str, object] = {}


def scene(scene_id: str):
    def register(fn):
        SCENE_FNS[scene_id] = fn
        return fn
    return register


def repo_root() -> Path:
    return Path(__file__).resolve().parent.parent


def output_dir() -> Path:
    path = repo_root() / "app" / "src" / "main" / "assets" / "gallery"
    path.mkdir(parents=True, exist_ok=True)
    return path


def rng_for(index: int) -> random.Random:
    return random.Random(SEED_BASE + index * 1009)


# ---------------------------------------------------------------------------
# Drawing toolkit (all coordinates are absolute pixels on the SIZE canvas)
# ---------------------------------------------------------------------------

def gradient(top: tuple[int, int, int], bottom: tuple[int, int, int],
             size: int = SIZE) -> Image.Image:
    """Vertical two-stop gradient as an RGB image (cheap column resize)."""
    column = Image.new("RGB", (1, size))
    px = column.load()
    for y in range(size):
        t = y / max(1, size - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return column.resize((size, size), Image.Resampling.BILINEAR)


def base_canvas(top, bottom) -> Image.Image:
    return gradient(top, bottom).convert("RGBA")


def new_layer() -> Image.Image:
    return Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))


def composite(img: Image.Image, layer: Image.Image) -> None:
    img.alpha_composite(layer)


def blurred(layer: Image.Image, radius: float) -> Image.Image:
    return layer.filter(ImageFilter.GaussianBlur(radius))


def glow(img: Image.Image, cx: float, cy: float, r: float,
         color: tuple[int, int, int], alpha: int, blur_r: float | None = None) -> None:
    layer = new_layer()
    d = ImageDraw.Draw(layer)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color + (alpha,))
    if blur_r is not None:
        layer = blurred(layer, blur_r)
    composite(img, layer)


def soft_ellipse(img: Image.Image, box: tuple[float, float, float, float],
                 color: tuple[int, int, int], alpha: int, blur_r: float = 18.0) -> None:
    layer = new_layer()
    d = ImageDraw.Draw(layer)
    d.ellipse(box, fill=color + (alpha,))
    composite(img, blurred(layer, blur_r))


def rr(d: ImageDraw.ImageDraw, box, radius: float, fill=None, outline=None,
       width: int = 1) -> None:
    d.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def poly(d: ImageDraw.ImageDraw, points, fill) -> None:
    d.polygon([(float(x), float(y)) for x, y in points], fill=fill)


def ell(d: ImageDraw.ImageDraw, box, fill=None, outline=None, width: int = 1) -> None:
    d.ellipse(box, fill=fill, outline=outline, width=width)


def line(d: ImageDraw.ImageDraw, points, fill, width: int = 1) -> None:
    d.line([(float(x), float(y)) for x, y in points], fill=fill, width=width,
           joint="curve")


def star4(d: ImageDraw.ImageDraw, x: float, y: float, r: float, color) -> None:
    d.polygon([
        (x, y - r), (x + r * 0.26, y - r * 0.26), (x + r, y),
        (x + r * 0.26, y + r * 0.26), (x, y + r), (x - r * 0.26, y + r * 0.26),
        (x - r, y), (x - r * 0.26, y - r * 0.26),
    ], fill=color)


def star_field(d: ImageDraw.ImageDraw, r: random.Random, count: int,
               colors, y_max: float = 1.0, x0: float = 0.0, x1: float = 1.0,
               r_min: float = 1.6, r_max: float = 4.2, four_ratio: float = 0.3) -> None:
    for _ in range(count):
        x = r.uniform(x0, x1) * SIZE
        y = r.uniform(0.0, y_max) * SIZE
        rad = r.uniform(r_min, r_max)
        color = r.choice(colors)
        if r.random() < four_ratio:
            star4(d, x, y, rad * 2.4, color)
        else:
            d.ellipse((x - rad, y - rad, x + rad, y + rad), fill=color)


def cloud(d: ImageDraw.ImageDraw, x: float, y: float, scale: float,
          color=(255, 255, 255), alpha: int = 255) -> None:
    """Soft cartoon cloud centred at (x, y); scale is a unit size in px."""
    fill = color + (alpha,) if len(color) == 3 else color
    for dx, dy, rx, ry in [
        (-1.55, 0.22, 1.05, 0.60), (-0.55, -0.34, 0.98, 0.72),
        (0.55, -0.22, 1.12, 0.70), (1.55, 0.26, 0.92, 0.54),
        (0.0, 0.28, 1.72, 0.58),
    ]:
        d.ellipse((x + (dx - rx) * scale, y + (dy - ry) * scale,
                   x + (dx + rx) * scale, y + (dy + ry) * scale), fill=fill)


def bird(d: ImageDraw.ImageDraw, x: float, y: float, scale: float,
         color=(46, 34, 44), width: int = 5) -> None:
    w = max(2, int(width * scale))
    d.line([
        (x - 17 * scale, y + 2 * scale), (x - 8 * scale, y - 8 * scale),
        (x, y), (x + 8 * scale, y - 8 * scale), (x + 17 * scale, y + 2 * scale),
    ], fill=color, width=w, joint="curve")


def pine(d: ImageDraw.ImageDraw, x: float, y0: float, h: float,
         color=(38, 92, 58), snow=None) -> None:
    """Layered conifer; (x, y0) is the ground point at the trunk base."""
    d.rectangle((x - h * 0.045, y0 - h * 0.15, x + h * 0.045, y0),
                fill=(88, 60, 38))
    tiers = [(0.00, 0.62, 1.00), (0.26, 0.55, 0.80), (0.50, 0.48, 0.60)]
    for bottom_f, th_f, w_f in tiers:
        by = y0 - h * bottom_f
        ty = by - h * th_f
        hw = h * w_f * 0.5
        d.polygon([(x, ty), (x - hw, by), (x + hw, by)], fill=color)
        if snow is not None:
            d.polygon([
                (x, ty),
                (x - hw * 0.46, ty + h * th_f * 0.46),
                (x + hw * 0.46, ty + h * th_f * 0.46),
            ], fill=snow)


def round_tree(d: ImageDraw.ImageDraw, x: float, y0: float, h: float,
               trunk=(96, 64, 40), canopy=((46, 110, 66), (64, 138, 82), (88, 160, 96))) -> None:
    d.rectangle((x - h * 0.05, y0 - h * 0.42, x + h * 0.05, y0), fill=trunk)
    cy = y0 - h * 0.62
    for (dx, dy, rad, col) in [
        (0.0, -0.10, 0.30, canopy[0]), (-0.20, 0.02, 0.24, canopy[1]),
        (0.20, 0.02, 0.24, canopy[1]), (0.0, 0.10, 0.26, canopy[2]),
        (-0.08, -0.22, 0.22, canopy[2]), (0.12, -0.20, 0.20, canopy[1]),
    ]:
        r = h * rad
        d.ellipse((x + dx * h - r, cy + dy * h - r,
                   x + dx * h + r, cy + dy * h + r), fill=col)


def grass_blades(d: ImageDraw.ImageDraw, r: random.Random, count: int,
                 y_top: float, y_bottom: float, colors, x0: float = 0.0,
                 x1: float = 1.0, h_min: float = 14.0, h_max: float = 46.0) -> None:
    for _ in range(count):
        x = r.uniform(x0, x1) * SIZE
        y = r.uniform(y_top, y_bottom) * SIZE
        h = r.uniform(h_min, h_max)
        lean = r.uniform(-10, 10)
        d.line([(x, y), (x + lean, y - h)], fill=r.choice(colors), width=r.randint(2, 4))


def write_jpeg(img: Image.Image, path: Path) -> None:
    img.convert("RGB").save(path, "JPEG", quality=JPEG_QUALITY, optimize=True,
                            subsampling=2)


# ---------------------------------------------------------------------------
# 1. sunset-mountains — layered ridges, big sun, birds, lake reflection
# ---------------------------------------------------------------------------

@scene("sunset-mountains")
def _sunset_mountains(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x24, 0x14, 0x4E), (0xF6, 0x9A, 0x4B))
    d = ImageDraw.Draw(img)

    # Warm horizon glow and the setting sun.
    glow(img, S_ * 0.50, S_ * 0.60, S_ * 0.40, (255, 176, 92), 150, blur_r=90)
    sx, sy, sr = S_ * 0.50, S_ * 0.60, 148
    ell(d, (sx - sr, sy - sr, sx + sr, sy + sr), fill=(255, 214, 120))
    ell(d, (sx - sr * 0.70, sy - sr * 0.70, sx + sr * 0.70, sy + sr * 0.70),
        fill=(255, 238, 182))

    # Sunset-tinted clouds.
    for cx, cy, sc, col, al in [
        (0.16, 0.18, 84, (255, 190, 170), 160),
        (0.80, 0.15, 96, (255, 170, 190), 150),
        (0.66, 0.33, 62, (255, 214, 180), 140),
        (0.28, 0.37, 56, (214, 150, 190), 130),
        (0.90, 0.40, 48, (255, 200, 170), 120),
    ]:
        cloud(d, cx * S_, cy * S_, sc, color=col, alpha=al)

    # Birds scattered through the upper sky.
    for bx, by, bs in [(0.14, 0.10, 1.0), (0.24, 0.15, 0.8), (0.40, 0.09, 0.75),
                       (0.58, 0.12, 0.7), (0.88, 0.30, 0.9), (0.74, 0.08, 0.65),
                       (0.08, 0.34, 0.7), (0.93, 0.10, 0.6)]:
        bird(d, bx * S_, by * S_, bs, color=(38, 24, 52), width=5)

    def ridge(peaks, base_y, color, snow=None):
        pts = [(0, base_y * S_)]
        for xf, yf in peaks:
            pts.append((xf * S_, yf * S_))
        pts += [(S_, base_y * S_), (S_, S_), (0, S_)]
        poly(d, pts, color)
        for xf, yf, wf in (snow or []):
            px, py, pw = xf * S_, yf * S_, wf * S_
            poly(d, [(px - pw * 0.5, py + pw * 0.55), (px, py),
                     (px + pw * 0.5, py + pw * 0.55)], fill=(246, 240, 248))

    # Far hazy ridge with snow caps on its highest peaks.
    ridge([(0.00, 0.66), (0.10, 0.60), (0.20, 0.64), (0.30, 0.55), (0.42, 0.62),
           (0.52, 0.58), (0.62, 0.52), (0.72, 0.61), (0.82, 0.56), (0.92, 0.63),
           (1.0, 0.60)], 0.74, (0x8A, 0x5A, 0x9C),
          snow=[(0.30, 0.55, 0.10), (0.62, 0.52, 0.12), (0.82, 0.56, 0.09)])
    # Mid ridge.
    ridge([(0.00, 0.74), (0.08, 0.68), (0.18, 0.72), (0.28, 0.64), (0.40, 0.70),
           (0.50, 0.66), (0.60, 0.62), (0.70, 0.69), (0.80, 0.64), (0.90, 0.70),
           (1.0, 0.67)], 0.82, (0x5E, 0x33, 0x74),
          snow=[(0.28, 0.64, 0.09), (0.60, 0.62, 0.10)])

    # Lake band with the sun's reflection and ripple lines.
    lake_top = S_ * 0.80
    lake = gradient((0x5B, 0x2E, 0x6E), (0x1E, 0x10, 0x3E)).convert("RGBA")
    img.paste(lake, (0, int(lake_top)))
    d = ImageDraw.Draw(img)
    for i in range(30):
        y = lake_top + 8 + i * (S_ - lake_top) / 30
        w = 100 + i * 15 + r.uniform(-26, 26)
        a = max(16, 130 - i * 4)
        L = new_layer()
        ld = ImageDraw.Draw(L)
        ld.line([(sx - w / 2 + r.uniform(-12, 12), y),
                 (sx + w / 2 + r.uniform(-12, 12), y)],
                fill=(255, 206, 120, a), width=r.randint(4, 9))
        composite(img, L)
    for _ in range(70):
        y = r.uniform(lake_top + 6, S_ - 6)
        x = r.uniform(0, S_)
        ln = r.uniform(30, 130)
        d.line([(x, y), (x + ln, y + r.uniform(-2, 2))], fill=(255, 220, 200, 42), width=2)
    for yf, col, al in [(0.845, (0x33, 0x1B, 0x47), 120), (0.905, (0x24, 0x12, 0x38), 150)]:
        L = new_layer()
        ld = ImageDraw.Draw(L)
        ld.rectangle((0, yf * S_, S_, yf * S_ + 26), fill=col + (al,))
        composite(img, L)

    # Dark pine silhouettes on the near shores at both bottom corners.
    for tx, th in [(0.04, 230), (0.11, 160), (0.96, 250), (0.89, 170),
                   (0.00, 140), (1.0, 150)]:
        pine(d, tx * S_, S_ * 1.02, th, color=(22, 13, 36))
    return img




# ---------------------------------------------------------------------------
# 2. night-city — moon, stars, layered skyline with lit windows, river glow
# ---------------------------------------------------------------------------

@scene("night-city")
def _night_city(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x07, 0x0B, 0x28), (0x3A, 0x2E, 0x6B))
    d = ImageDraw.Draw(img)

    star_field(d, r, 260, [(255, 255, 255), (210, 224, 255), (255, 240, 200)],
               y_max=0.62, r_min=1.4, r_max=3.6, four_ratio=0.35)

    # Moon with halo and craters.
    mx, my, mr = S_ * 0.80, S_ * 0.18, 92
    glow(img, mx, my, mr * 2.6, (240, 240, 220), 60, blur_r=60)
    ell(d, (mx - mr, my - mr, mx + mr, my + mr), fill=(246, 241, 222))
    for cx, cy, cr in [(mx - 26, my - 18, 16), (mx + 24, my + 22, 22),
                       (mx + 30, my - 30, 11), (mx - 6, my + 34, 10)]:
        ell(d, (cx - cr, cy - cr, cx + cr, cy + cr), fill=(214, 208, 190))

    # A few drifting night clouds.
    for cx, cy, sc in [(0.20, 0.16, 70), (0.52, 0.10, 56), (0.36, 0.30, 48)]:
        cloud(d, cx * S_, cy * S_, sc, color=(90, 96, 150), alpha=120)

    def building_layer(base_y, color, win_colors, h_range, w_range, lit_ratio,
                       win=(16, 22), gap=10):
        x = -20
        while x < S_ + 20:
            bw = r.uniform(*w_range)
            bh = r.uniform(*h_range)
            top = base_y - bh
            d.rectangle((x, top, x + bw, base_y), fill=color)
            # Rooftop details: antenna / water tank / setback.
            if r.random() < 0.4:
                ax = x + bw * r.uniform(0.3, 0.7)
                d.line([(ax, top), (ax, top - r.uniform(24, 70))], fill=color, width=5)
                if r.random() < 0.5:
                    ell(d, (ax - 14, top - 44, ax + 14, top - 18), fill=color)
            elif r.random() < 0.4:
                d.rectangle((x + bw * 0.2, top - 26, x + bw * 0.8, top), fill=color)
            # Windows grid.
            wx = x + gap
            wy = top + 18
            while wy < base_y - 16:
                while wx < x + bw - gap - win[0]:
                    if r.random() < lit_ratio:
                        wc = r.choice(win_colors)
                        glow(img, wx + win[0] / 2, wy + win[1] / 2, 16, wc, 46, blur_r=8)
                        d.rectangle((wx, wy, wx + win[0], wy + win[1]), fill=wc)
                    else:
                        d.rectangle((wx, wy, wx + win[0], wy + win[1]),
                                    fill=(color[0] + 18, color[1] + 22, color[2] + 40))
                    wx += win[0] + gap
                wx = x + gap
                wy += win[1] + gap
            x += bw + r.uniform(4, 18)

    # Far skyline (lighter, sparse windows), mid, near (dark, dense warm windows).
    building_layer(S_ * 0.78, (0x2A, 0x35, 0x66),
                   [(180, 200, 255), (255, 226, 150)], (180, 360), (90, 170), 0.30,
                   win=(12, 16), gap=12)
    building_layer(S_ * 0.88, (0x1A, 0x23, 0x47),
                   [(255, 215, 106), (255, 236, 180), (159, 216, 255)],
                   (260, 520), (110, 210), 0.52, win=(16, 22), gap=12)
    building_layer(S_ * 1.02, (0x0E, 0x14, 0x30),
                   [(255, 205, 92), (255, 228, 160), (140, 200, 255)],
                   (300, 620), (130, 240), 0.62, win=(20, 26), gap=14)

    # River / promenade at the very bottom with vertical light reflections.
    d.rectangle((0, S_ * 0.94, S_, S_), fill=(0x0A, 0x0F, 0x26))
    for _ in range(120):
        x = r.uniform(0, S_)
        y = r.uniform(S_ * 0.945, S_ - 4)
        c = r.choice([(255, 210, 110), (150, 200, 255), (255, 236, 180)])
        d.line([(x, y), (x + r.uniform(6, 40), y)], fill=c + (r.randint(40, 120),), width=2)
    return img


# ---------------------------------------------------------------------------
# 3. ocean-lighthouse — sea, boat, rocky headland, striped lighthouse + beam
# ---------------------------------------------------------------------------

@scene("ocean-lighthouse")
def _ocean_lighthouse(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x8F, 0xD4, 0xF2), (0xEA, 0xF8, 0xFF))
    d = ImageDraw.Draw(img)

    # Sun + soft clouds.
    glow(img, S_ * 0.20, S_ * 0.20, 150, (255, 244, 200), 120, blur_r=60)
    ell(d, (S_ * 0.20 - 70, S_ * 0.20 - 70, S_ * 0.20 + 70, S_ * 0.20 + 70),
        fill=(255, 246, 214))
    for cx, cy, sc in [(0.55, 0.14, 80), (0.82, 0.26, 64), (0.36, 0.30, 52)]:
        cloud(d, cx * S_, cy * S_, sc, color=(255, 255, 255), alpha=235)
    for bx, by, bs in [(0.42, 0.20, 0.8), (0.50, 0.26, 0.6), (0.12, 0.34, 0.7)]:
        bird(d, bx * S_, by * S_, bs, color=(40, 60, 80), width=4)

    horizon = S_ * 0.50
    sea = gradient((0x2E, 0x86, 0xC1), (0x12, 0x3E, 0x63)).convert("RGBA")
    img.paste(sea, (0, int(horizon)))
    d = ImageDraw.Draw(img)

    # Wave bands and foam streaks.
    for i in range(26):
        y = horizon + 14 + i * (S_ - horizon) / 26
        amp = 6 + i * 0.5
        pts = []
        x = -20
        while x <= S_ + 20:
            pts.append((x, y + math.sin(x * 0.012 + i) * amp))
            x += 40
        d.line(pts, fill=(255, 255, 255, 60 + i * 3), width=3)
    for _ in range(90):
        x = r.uniform(0, S_); y = r.uniform(horizon + 10, S_)
        ln = r.uniform(24, 120)
        d.line([(x, y), (x + ln, y + r.uniform(-3, 3))],
               fill=(220, 240, 250, r.randint(50, 150)), width=r.randint(2, 5))

    # Rocky headland on the right.
    head = [(S_ * 0.66, S_), (S_ * 0.68, S_ * 0.74), (S_ * 0.74, S_ * 0.66),
            (S_ * 0.82, S_ * 0.62), (S_ * 0.92, S_ * 0.66), (S_, S_ * 0.70),
            (S_, S_)]
    poly(d, head, (0x6B, 0x62, 0x58))
    poly(d, [(S_ * 0.70, S_ * 0.78), (S_ * 0.78, S_ * 0.68), (S_ * 0.88, S_ * 0.70),
             (S_ * 0.96, S_ * 0.78), (S_, S_ * 0.80), (S_, S_) , (S_ * 0.70, S_)],
         fill=(0x54, 0x4C, 0x44))
    for _ in range(26):
        rx = r.uniform(0.70, 0.99) * S_; ry = r.uniform(0.70, 0.99) * S_
        rr_ = r.uniform(10, 34)
        ell(d, (rx - rr_, ry - rr_ * 0.7, rx + rr_, ry + rr_ * 0.7),
            fill=r.choice([(0x7C, 0x74, 0x68), (0x4A, 0x43, 0x3C), (0x8A, 0x82, 0x74)]))
    # Foam around rocks.
    for _ in range(18):
        fx = r.uniform(0.66, 0.99) * S_; fy = r.uniform(0.70, 0.86) * S_
        d.arc((fx - 30, fy - 12, fx + 30, fy + 12), 0, 180, fill=(255, 255, 255, 200), width=5)

    # Lighthouse tower (white with red stripes) standing on the headland.
    lx = S_ * 0.84
    base_y = S_ * 0.665
    top_y = S_ * 0.24
    tw_b, tw_t = 96, 60
    tower = [(lx - tw_b / 2, base_y), (lx + tw_b / 2, base_y),
             (lx + tw_t / 2, top_y + 70), (lx - tw_t / 2, top_y + 70)]
    poly(d, tower, (0xF7, 0xF4, 0xEC))
    # Red stripes clipped to tower shape via horizontal bands.
    for i, fy in enumerate([0.30, 0.52, 0.74]):
        y0 = top_y + 70 + (base_y - top_y - 70) * fy
        y1 = y0 + 46
        t0 = (y0 - (top_y + 70)) / max(1, base_y - top_y - 70)
        t1 = (y1 - (top_y + 70)) / max(1, base_y - top_y - 70)
        w0 = tw_t + (tw_b - tw_t) * t0
        w1 = tw_t + (tw_b - tw_t) * t1
        poly(d, [(lx - w0 / 2, y0), (lx + w0 / 2, y0),
                 (lx + w1 / 2, y1), (lx - w1 / 2, y1)], fill=(0xD2, 0x3B, 0x2E))
    # Door + windows.
    rr(d, (lx - 22, base_y - 64, lx + 22, base_y), 10, fill=(0x5A, 0x3A, 0x28))
    for wy in [top_y + 150, top_y + 250]:
        rr(d, (lx - 12, wy, lx + 12, wy + 26), 6, fill=(0x2E, 0x4A, 0x66))
    # Gallery + lantern + roof.
    d.rectangle((lx - 52, top_y + 52, lx + 52, top_y + 74), fill=(0x3A, 0x33, 0x2C))
    rr(d, (lx - 34, top_y - 6, lx + 34, top_y + 56), 8, fill=(0xFF, 0xE9, 0xA8),
       outline=(0x3A, 0x33, 0x2C), width=4)
    glow(img, lx, top_y + 24, 70, (255, 220, 120), 170, blur_r=40)
    poly(d, [(lx - 46, top_y - 6), (lx, top_y - 52), (lx + 46, top_y - 6)],
         fill=(0xC0, 0x32, 0x28))
    d.line([(lx, top_y - 52), (lx, top_y - 84)], fill=(0x3A, 0x33, 0x2C), width=6)
    # Light beam sweeping left across the sky.
    beam = new_layer(); bd = ImageDraw.Draw(beam)
    bd.polygon([(lx - 10, top_y + 20), (lx + 10, top_y + 28),
                (S_ * 0.06, top_y - 120), (S_ * 0.06, top_y + 150)],
               fill=(255, 236, 170, 46))
    composite(img, beam)

    # Sailboat on the left water.
    bx, by = S_ * 0.26, S_ * 0.66
    poly(d, [(bx - 110, by), (bx + 120, by), (bx + 78, by + 46), (bx - 78, by + 46)],
         fill=(0x6E, 0x44, 0x26))
    d.line([(bx, by), (bx, by - 250)], fill=(0x4A, 0x33, 0x22), width=8)
    poly(d, [(bx + 6, by - 240), (bx + 6, by - 14), (bx + 150, by - 14)],
         fill=(252, 250, 244))
    poly(d, [(bx - 6, by - 220), (bx - 6, by - 18), (bx - 120, by - 18)],
         fill=(0xF2, 0xE8, 0xD4))
    # Boat reflection.
    for i in range(10):
        y = by + 56 + i * 12
        d.line([(bx - 70 + r.uniform(-10, 10), y), (bx + 70 + r.uniform(-10, 10), y)],
               fill=(255, 255, 255, 70 - i * 5), width=4)
    return img


# ---------------------------------------------------------------------------
# 4. forest-fox — sunlit woodland with a seated orange fox, ferns, mushrooms
# ---------------------------------------------------------------------------

@scene("forest-fox")
def _forest_fox(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0xD8, 0xEF, 0xC4), (0x4E, 0x8A, 0x4A))
    d = ImageDraw.Draw(img)

    # Dappled light shafts from the canopy.
    for sx, wdt, al in [(0.30, 150, 40), (0.52, 220, 34), (0.72, 130, 30)]:
        L = new_layer(); ld = ImageDraw.Draw(L)
        ld.polygon([(sx * S_ - wdt / 2, 0), (sx * S_ + wdt / 2, 0),
                    (sx * S_ + wdt * 1.4, S_ * 0.78), (sx * S_ - wdt * 1.4, S_ * 0.78)],
                   fill=(255, 246, 200, al))
        composite(img, L)

    # Distant tree trunks and soft canopies.
    for tx, th, col in [(0.10, 760, (0x3C, 0x7A, 0x44)), (0.22, 620, (0x4C, 0x8C, 0x4E)),
                        (0.80, 680, (0x3C, 0x7A, 0x44)), (0.92, 800, (0x33, 0x6B, 0x3C)),
                        (0.66, 560, (0x5A, 0x9A, 0x56)), (0.38, 520, (0x5A, 0x9A, 0x56))]:
        round_tree(d, tx * S_, S_ * 0.92, th,
                   canopy=(col, tuple(min(255, c + 18) for c in col),
                           tuple(min(255, c + 34) for c in col)))
    # Framing foreground trunks at both edges.
    d.rectangle((0, 0, 96, S_), fill=(0x5E, 0x3D, 0x26))
    d.rectangle((S_ - 96, 0, S_, S_), fill=(0x54, 0x36, 0x20))
    for ty in range(0, S_, 120):
        d.line([(10, ty), (86, ty + 30)], fill=(0x4A, 0x2E, 0x1C), width=6)
        d.line([(S_ - 86, ty + 20), (S_ - 10, ty + 50)], fill=(0x46, 0x2C, 0x1A), width=6)
    # Edge canopy leaves.
    for _ in range(40):
        side = r.choice([0, 1])
        x = r.uniform(0, 0.22) * S_ if side == 0 else r.uniform(0.78, 1.0) * S_
        y = r.uniform(0, 0.42) * S_
        rad = r.uniform(40, 110)
        ell(d, (x - rad, y - rad, x + rad, y + rad),
            fill=r.choice([(0x2F, 0x6B, 0x3A), (0x3E, 0x80, 0x46), (0x4E, 0x9A, 0x51)]))

    # Grass mound / forest floor.
    mound = [(0, S_), (0, S_ * 0.80), (S_ * 0.25, S_ * 0.74), (S_ * 0.55, S_ * 0.78),
             (S_ * 0.80, S_ * 0.72), (S_, S_ * 0.78), (S_, S_)]
    poly(d, mound, (0x3E, 0x7A, 0x3E))
    poly(d, [(0, S_ * 0.88), (S_ * 0.3, S_ * 0.82), (S_ * 0.6, S_ * 0.86),
             (S_, S_ * 0.80), (S_, S_), (0, S_)], fill=(0x33, 0x66, 0x33))
    grass_blades(d, r, 260, 0.74, 1.0, [(0x5F, 0xA8, 0x5A), (0x7C, 0xBF, 0x6A), (0x2C, 0x5A, 0x2E), (0x8F, 0xCB, 0x78)],
                 h_min=16, h_max=52)

    # ---- Fox (centre) ----
    fx, fy = S_ * 0.50, S_ * 0.66
    orange = (0xE8, 0x74, 0x3B)
    orange_d = (0xC8, 0x55, 0x28)
    cream = (0xFB, 0xF0, 0xDC)
    dark = (0x3A, 0x24, 0x18)
    # Bushy tail curving to the fox's left with white tip (behind body).
    tail_pts = [(fx - 120, fy + 120), (fx - 300, fy + 150), (fx - 380, fy + 60),
                (fx - 330, fy - 60), (fx - 240, fy - 30), (fx - 180, fy + 60)]
    for i, (tx, ty, tr) in enumerate([
        (fx - 150, fy + 110, 92), (fx - 230, fy + 120, 104), (fx - 300, fy + 80, 100),
        (fx - 340, fy + 10, 88), (fx - 318, fy - 52, 74),
    ]):
        ell(d, (tx - tr, ty - tr * 0.92, tx + tr, ty + tr * 0.92),
            fill=orange if i < 4 else cream)
    ell(d, (fx - 372, fy - 92, fx - 286, fy + 10), fill=cream)  # white tail tip
    # Body (seated, rounded).
    ell(d, (fx - 168, fy - 150, fx + 168, fy + 210), fill=orange)
    ell(d, (fx - 150, fy + 60, fx + 150, fy + 226), fill=orange_d)  # haunch shade
    # Cream chest / belly.
    ell(d, (fx - 86, fy - 60, fx + 86, fy + 200), fill=cream)
    # Front legs + dark paws.
    rr(d, (fx - 78, fy + 60, fx - 30, fy + 232), 26, fill=orange)
    rr(d, (fx + 30, fy + 60, fx + 78, fy + 232), 26, fill=orange)
    ell(d, (fx - 92, fy + 206, fx - 18, fy + 252), fill=dark)
    ell(d, (fx + 18, fy + 206, fx + 92, fy + 252), fill=dark)
    # Head.
    hy = fy - 232
    ell(d, (fx - 132, hy - 118, fx + 132, hy + 128), fill=orange)
    # Ears (triangles with dark tips + inner cream).
    for sgn in (-1, 1):
        ex = fx + sgn * 92
        poly(d, [(ex - 52, hy - 70), (ex + sgn * 10, hy - 232), (ex + 58, hy - 60)],
             fill=orange)
        poly(d, [(ex + sgn * 6, hy - 196), (ex + sgn * 12, hy - 232),
                 (ex + 40, hy - 96)], fill=dark)
        poly(d, [(ex - 26, hy - 84), (ex + sgn * 8, hy - 170), (ex + 30, hy - 80)],
             fill=cream)
    # White cheek / muzzle patches.
    ell(d, (fx - 104, hy - 10, fx - 8, hy + 118), fill=cream)
    ell(d, (fx + 8, hy - 10, fx + 104, hy + 118), fill=cream)
    ell(d, (fx - 58, hy + 40, fx + 58, hy + 132), fill=cream)
    # Eyes.
    for ex in (fx - 52, fx + 52):
        ell(d, (ex - 17, hy - 30, ex + 17, hy + 4), fill=dark)
        ell(d, (ex - 8, hy - 24, ex + 2, hy - 14), fill=(255, 255, 255))
    # Nose + mouth.
    ell(d, (fx - 20, hy + 52, fx + 20, hy + 82), fill=dark)
    d.line([(fx, hy + 80), (fx, hy + 100)], fill=dark, width=5)
    d.arc((fx - 34, hy + 84, fx, hy + 118), 10, 170, fill=dark, width=5)
    d.arc((fx, hy + 84, fx + 34, hy + 118), 10, 170, fill=dark, width=5)
    # Whiskers.
    for sgn in (-1, 1):
        for wy in (hy + 66, hy + 84, hy + 102):
            d.line([(fx + sgn * 40, wy), (fx + sgn * 150, wy - 14 + (wy - hy) * 0.1)],
                   fill=(255, 255, 255, 220), width=3)

    # Foreground details: ferns, spotted mushrooms, flowers, butterfly.
    def fern(x, y, h, col):
        d.line([(x, y), (x, y - h)], fill=col, width=6)
        for i in range(1, 7):
            yy = y - h * i / 7
            ln = h * 0.30 * (1 - i / 9)
            for sgn in (-1, 1):
                d.line([(x, yy), (x + sgn * ln, yy - h * 0.10)], fill=col, width=5)
    for fx0, fy0, fh in [(0.16, 1.02 * S_, 230), (0.84, 1.02 * S_, 250),
                         (0.08, 0.98 * S_, 170), (0.93, 0.99 * S_, 180)]:
        fern(fx0, fy0, fh, (0x2C, 0x6B, 0x3A))
    for mx, my, ms in [(0.24, 0.93 * S_, 1.0), (0.72, 0.95 * S_, 0.8),
                       (0.80, 0.90 * S_, 0.6)]:
        rr(d, (mx - 16 * ms, my - 40 * ms, mx + 16 * ms, my + 10 * ms), 8, fill=(0xF2, 0xE6, 0xD0))
        d.pieslice((mx - 52 * ms, my - 78 * ms, mx + 52 * ms, my + 10 * ms), 180, 360,
                   fill=(0xD2, 0x3B, 0x2E))
        for dx, dy in [(-24, -40), (6, -52), (26, -34), (-4, -28)]:
            ell(d, (mx + dx * ms - 7 * ms, my + dy * ms - 7 * ms,
                    mx + dx * ms + 7 * ms, my + dy * ms + 7 * ms), fill=(255, 244, 224))
    for _ in range(26):
        x = r.uniform(0.04, 0.96) * S_; y = r.uniform(0.80, 0.99) * S_
        col = r.choice([(0xFF, 0xF2, 0xCC), (0xFF, 0x9E, 0xB0), (0xC9, 0xA7, 0xEB)])
        for a in range(5):
            ang = a * math.tau / 5
            px = x + math.cos(ang) * 9; py = y + math.sin(ang) * 9
            ell(d, (px - 7, py - 7, px + 7, py + 7), fill=col)
        ell(d, (x - 6, y - 6, x + 6, y + 6), fill=(0xF2, 0xC1, 0x4E))
    # Butterfly near the fox.
    bx, by = S_ * 0.70, S_ * 0.40
    ell(d, (bx - 34, by - 26, bx - 4, by + 18), fill=(0x6C, 0x4B, 0xC4))
    ell(d, (bx + 4, by - 26, bx + 34, by + 18), fill=(0x8E, 0x6B, 0xE0))
    d.line([(bx, by - 18), (bx, by + 22)], fill=(0x2B, 0x20, 0x33), width=5)
    return img


# ---------------------------------------------------------------------------
# 5. desert-cactus — starry dusk dunes with saguaros and crescent moon
# ---------------------------------------------------------------------------

@scene("desert-cactus")
def _desert_cactus(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x10, 0x16, 0x3A), (0xE0, 0x8A, 0x5B))
    d = ImageDraw.Draw(img)

    star_field(d, r, 220, [(255, 255, 255), (255, 236, 200), (200, 220, 255)],
               y_max=0.58, r_min=1.4, r_max=3.8, four_ratio=0.4)
    # Crescent moon (disc + offset sky-coloured disc).
    mx, my, mr = S_ * 0.74, S_ * 0.16, 78
    glow(img, mx, my, mr * 2.2, (250, 240, 210), 70, blur_r=50)
    ell(d, (mx - mr, my - mr, mx + mr, my + mr), fill=(0xF7, 0xEF, 0xD2))
    ell(d, (mx - mr * 0.42, my - mr * 0.55, mx + mr * 1.05, my + mr * 1.05),
        fill=(0x1B, 0x22, 0x4E))
    # Shooting star.
    sx, sy = S_ * 0.18, S_ * 0.12
    L = new_layer(); ld = ImageDraw.Draw(L)
    ld.line([(sx, sy), (sx + 220, sy + 90)], fill=(255, 255, 255, 200), width=5)
    composite(img, blurred(L, 2))
    star4(d, sx, sy, 16, (255, 255, 255))

    # Dune layers.
    def dune(y_base, amp, color, phase):
        pts = [(0, S_)]
        x = 0
        pts.append((0, y_base))
        while x <= S_:
            y = y_base + math.sin(x * 0.004 + phase) * amp + math.sin(x * 0.011 + phase) * amp * 0.3
            pts.append((x, y))
            x += 24
        pts += [(S_, S_)]
        poly(d, pts, color)
        # Crest highlight.
        crest = []
        x = 0
        while x <= S_:
            y = y_base + math.sin(x * 0.004 + phase) * amp + math.sin(x * 0.011 + phase) * amp * 0.3
            crest.append((x, y))
            x += 24
        d.line(crest, fill=tuple(min(255, c + 26) for c in color), width=5)

    dune(S_ * 0.60, 34, (0xD9, 0xA0, 0x66), 0.4)
    dune(S_ * 0.70, 46, (0xC9, 0x8A, 0x4B), 2.1)
    dune(S_ * 0.82, 52, (0xA8, 0x6A, 0x38), 4.0)
    dune(S_ * 0.94, 40, (0x8A, 0x52, 0x2C), 1.2)
    # Wind ripple arcs on the foreground dune.
    for _ in range(70):
        x = r.uniform(0, S_); y = r.uniform(S_ * 0.80, S_)
        w = r.uniform(40, 150)
        d.arc((x - w / 2, y - 10, x + w / 2, y + 14), 0, 180,
              fill=(255, 220, 170, 60), width=3)

    def saguaro(x, base_y, h, col=(0x3E, 0x7D, 0x4E)):
        w = h * 0.16
        # Main trunk with rounded top.
        rr(d, (x - w / 2, base_y - h, x + w / 2, base_y), w / 2, fill=col)
        ell(d, (x - w / 2, base_y - h - w / 2, x + w / 2, base_y - h + w / 2), fill=col)
        # Arms.
        for sgn, arm_f, up_f in [(-1, 0.55, 0.30), (1, 0.42, 0.24)]:
            ay = base_y - h * arm_f
            ah = h * up_f
            ax = x + sgn * w * 0.9
            rr(d, (min(x, ax) - w * 0.28, ay - 14, max(x, ax) + w * 0.28, ay + w * 0.5),
               w * 0.28, fill=col)
            rr(d, (ax - w * 0.28, ay - ah, ax + w * 0.28, ay + w * 0.5), w * 0.28, fill=col)
            ell(d, (ax - w * 0.28, ay - ah - w * 0.28, ax + w * 0.28, ay - ah + w * 0.28), fill=col)
        # Ribs.
        for off in (-0.28, 0.0, 0.28):
            d.line([(x + off * w, base_y - h + 18), (x + off * w, base_y - 6)],
                   fill=tuple(max(0, c - 26) for c in col), width=3)
        # Spines.
        for _ in range(int(h / 26)):
            yy = r.uniform(base_y - h + 20, base_y - 10)
            d.line([(x - w / 2, yy), (x - w / 2 - 7, yy - 4)], fill=(0xF2, 0xE8, 0xC8), width=2)
            d.line([(x + w / 2, yy), (x + w / 2 + 7, yy - 4)], fill=(0xF2, 0xE8, 0xC8), width=2)

    saguaro(S_ * 0.30, S_ * 0.90, 430)
    saguaro(S_ * 0.74, S_ * 0.92, 300, col=(0x35, 0x6E, 0x46))
    saguaro(S_ * 0.55, S_ * 0.80, 190, col=(0x46, 0x8A, 0x56))
    saguaro(S_ * 0.12, S_ * 0.97, 170, col=(0x35, 0x6E, 0x46))
    # Rocks and dry bushes.
    for rx, ry, rr_ in [(0.46, 0.95, 46), (0.62, 0.98, 30), (0.88, 0.96, 54), (0.20, 0.99, 26)]:
        ell(d, (rx * S_ - rr_, ry * S_ - rr_ * 0.6, rx * S_ + rr_, ry * S_ + rr_ * 0.6),
            fill=(0x7A, 0x52, 0x38))
    for bx, by in [(0.42, 0.90), (0.66, 0.88), (0.90, 0.90)]:
        for _ in range(14):
            a = r.uniform(-math.pi, 0)
            ln = r.uniform(20, 60)
            d.line([(bx * S_, by * S_),
                    (bx * S_ + math.cos(a) * ln, by * S_ + math.sin(a) * ln)],
                   fill=(0x6E, 0x4A, 0x2C), width=3)
    return img


# ---------------------------------------------------------------------------
# 6. space-planets — nebula, stars, ringed planet, two worlds, rocket
# ---------------------------------------------------------------------------

@scene("space-planets")
def _space_planets(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x05, 0x06, 0x0F), (0x1B, 0x11, 0x40))
    d = ImageDraw.Draw(img)

    # Nebula clouds.
    for cx, cy, rad, col, al in [
        (0.24, 0.30, 360, (0x7B, 0x3F, 0xC4), 70),
        (0.78, 0.66, 420, (0x2E, 0x6B, 0xC4), 60),
        (0.60, 0.20, 300, (0xC4, 0x3F, 0x8E), 52),
        (0.16, 0.82, 300, (0x2E, 0xA0, 0xB8), 46),
    ]:
        soft_ellipse(img, (cx * S_ - rad, cy * S_ - rad, cx * S_ + rad, cy * S_ + rad),
                     col, al, blur_r=120)
    star_field(d, r, 420, [(255, 255, 255), (200, 220, 255), (255, 236, 190), (220, 200, 255)],
               r_min=1.2, r_max=4.0, four_ratio=0.32)

    def planet(cx, cy, rad, base, bands, crater=None, ring=False):
        md = ImageDraw.Draw(img)
        box = (cx - rad, cy - rad, cx + rad, cy + rad)
        if ring:
            # Back half of the ring (behind the planet).
            md.ellipse((cx - rad * 1.9, cy - rad * 0.52, cx + rad * 1.9, cy + rad * 0.52),
                       outline=(0xE8, 0xC8, 0x8A), width=int(rad * 0.16))
            md.ellipse((cx - rad * 1.9, cy - rad * 0.52, cx + rad * 1.9, cy + rad * 0.52),
                       outline=(0xB8, 0x94, 0x5E), width=4)
        # Planet body with banded stripes masked to the circle.
        pl = new_layer(); pd = ImageDraw.Draw(pl)
        pd.ellipse(box, fill=base)
        for i, bc in enumerate(bands):
            by = cy - rad + (i + 0.5) * (2 * rad / len(bands))
            bh = 2 * rad / len(bands) * r.uniform(0.5, 0.9)
            pd.rectangle((cx - rad, by - bh / 2, cx + rad, by + bh / 2), fill=bc)
        if crater:
            for _ in range(7):
                ccx = cx + r.uniform(-0.6, 0.6) * rad
                ccy = cy + r.uniform(-0.6, 0.6) * rad
                cr = r.uniform(0.06, 0.16) * rad
                pd.ellipse((ccx - cr, ccy - cr, ccx + cr, ccy + cr), fill=crater)
        mask = Image.new("L", (S_, S_), 0)
        ImageDraw.Draw(mask).ellipse(box, fill=255)
        pl = Image.composite(pl, new_layer(), mask)
        composite(img, pl)
        # Terminator shading on the lower-right.
        shade = new_layer(); sd = ImageDraw.Draw(shade)
        sd.ellipse(box, fill=(0, 0, 0, 0))
        sd.pieslice(box, 20, 160, fill=(0, 0, 0, 70))
        smask = Image.new("L", (S_, S_), 0)
        ImageDraw.Draw(smask).ellipse(box, fill=255)
        shade = Image.composite(shade, new_layer(), smask)
        composite(img, shade)
        if ring:
            # Front half of the ring (in front of the planet).
            md.arc((cx - rad * 1.9, cy - rad * 0.52, cx + rad * 1.9, cy + rad * 0.52),
                   0, 180, fill=(0xF2, 0xD8, 0xA0), width=int(rad * 0.16))
            md.arc((cx - rad * 1.9, cy - rad * 0.52, cx + rad * 1.9, cy + rad * 0.52),
                   0, 180, fill=(0x8A, 0x6A, 0x40), width=4)

    # Big ringed gas giant upper-right.
    planet(S_ * 0.72, S_ * 0.30, 150, (0xE0, 0xA4, 0x58),
           [(0xE8, 0xB8, 0x72), (0xC8, 0x84, 0x44), (0xF0, 0xCE, 0x96),
            (0xB8, 0x74, 0x3C), (0xE0, 0xA4, 0x58)], ring=True)
    # Red cratered planet lower-left with a tiny moon.
    planet(S_ * 0.24, S_ * 0.70, 96, (0xC4, 0x4A, 0x3A),
           [(0xD2, 0x5E, 0x44), (0xA8, 0x38, 0x2E), (0xC4, 0x4A, 0x3A)],
           crater=(0x8A, 0x2C, 0x24))
    ell(d, (S_ * 0.10 - 22, S_ * 0.56 - 22, S_ * 0.10 + 22, S_ * 0.56 + 22),
        fill=(0xCF, 0xD6, 0xE8))
    # Blue ocean world lower-centre with continents + clouds.
    planet(S_ * 0.56, S_ * 0.80, 64, (0x2E, 0x6B, 0xC4),
           [(0x3A, 0x7E, 0xD8), (0x24, 0x56, 0xA8)])
    for _ in range(5):
        ccx = S_ * 0.56 + r.uniform(-0.5, 0.5) * 64
        ccy = S_ * 0.80 + r.uniform(-0.5, 0.5) * 64
        ell(d, (ccx - 16, ccy - 12, ccx + 16, ccy + 12), fill=(0x4E, 0xA8, 0x66))
    for _ in range(4):
        ccx = S_ * 0.56 + r.uniform(-0.6, 0.6) * 64
        ccy = S_ * 0.80 + r.uniform(-0.6, 0.6) * 64
        cloud(d, ccx, ccy, 16, color=(255, 255, 255), alpha=200)

    # Friendly little rocket upper-left with flame.
    rx, ry = S_ * 0.18, S_ * 0.26
    glow(img, rx, ry + 120, 90, (255, 160, 60), 150, blur_r=40)
    poly(d, [(rx - 34, ry + 96), (rx, ry + 190), (rx + 34, ry + 96)], fill=(0xFF, 0xB0, 0x3A))
    poly(d, [(rx - 18, ry + 96), (rx, ry + 150), (rx + 18, ry + 96)], fill=(0xFF, 0xE0, 0x8A))
    rr(d, (rx - 40, ry - 110, rx + 40, ry + 100), 40, fill=(0xF2, 0xF4, 0xFA))
    poly(d, [(rx - 40, ry - 60), (rx - 78, ry + 80), (rx - 40, ry + 92)], fill=(0xD2, 0x3B, 0x2E))
    poly(d, [(rx + 40, ry - 60), (rx + 78, ry + 80), (rx + 40, ry + 92)], fill=(0xD2, 0x3B, 0x2E))
    poly(d, [(rx - 40, ry - 100), (rx, ry - 170), (rx + 40, ry - 100)], fill=(0xD2, 0x3B, 0x2E))
    ell(d, (rx - 24, ry - 60, rx + 24, ry - 12), fill=(0x2E, 0x6B, 0xC4), outline=(0x3A, 0x33, 0x2C), width=6)
    return img


# ---------------------------------------------------------------------------
# 7. mandala — symmetric layered radial ornament with corner rosettes
# ---------------------------------------------------------------------------

@scene("mandala")
def _mandala(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x1A, 0x10, 0x2E), (0x3A, 0x22, 0x58))
    d = ImageDraw.Draw(img)
    cx = cy = S_ / 2
    gold = (0xE0, 0xA9, 0x3B)
    cream = (0xF7, 0xF2, 0xE7)
    teal = (0x2E, 0xC4, 0xB6)
    coral = (0xFF, 0x6B, 0x6B)
    violet = (0x9B, 0x5D, 0xE5)
    blue = (0x4D, 0x96, 0xFF)
    plum = (0x2A, 0x18, 0x44)

    glow(img, cx, cy, 720, (0x9B, 0x5D, 0xE5), 40, blur_r=160)

    def petal(ang, rc, length, width, fill, outline=None, ow=2):
        pts = []
        n = 16
        for i in range(n):
            t = math.tau * i / n
            lx = math.cos(t) * length / 2
            ly = math.sin(t) * width / 2
            x = cx + math.cos(ang) * (rc + lx) - math.sin(ang) * ly
            y = cy + math.sin(ang) * (rc + lx) + math.cos(ang) * ly
            pts.append((x, y))
        poly(d, pts, fill)
        if outline:
            d.line(pts + [pts[0]], fill=outline, width=ow, joint="curve")

    def ring_dots(radius, count, rad, colors, phase=0.0):
        for i in range(count):
            a = math.tau * i / count + phase
            x = cx + math.cos(a) * radius
            y = cy + math.sin(a) * radius
            ell(d, (x - rad, y - rad, x + rad, y + rad), fill=r.choice(colors))

    # Outer square frame + corner rosettes (keeps corner pieces distinctive).
    d.rectangle((26, 26, S_ - 26, S_ - 26), outline=gold + (200,), width=6)
    d.rectangle((48, 48, S_ - 48, S_ - 48), outline=cream + (120,), width=2)
    for kx, ky in [(118, 118), (S_ - 118, 118), (118, S_ - 118), (S_ - 118, S_ - 118)]:
        for i in range(8):
            a = math.tau * i / 8
            petal_at = None
            px = kx + math.cos(a) * 34
            py = ky + math.sin(a) * 34
            ell(d, (px - 16, py - 16, px + 16, py + 16),
                fill=[teal, coral, gold, violet][i % 4])
        ell(d, (kx - 18, ky - 18, kx + 18, ky + 18), fill=cream)
        ell(d, (kx - 8, ky - 8, kx + 8, ky + 8), fill=coral)
    for mx, my in [(S_ / 2, 30), (S_ / 2, S_ - 30), (30, S_ / 2), (S_ - 30, S_ / 2)]:
        star4(d, mx, my, 26, gold)

    # Outer dot ring + big petal ring.
    ring_dots(706, 48, 11, [gold, cream], phase=math.pi / 48)
    for i in range(24):
        a = math.tau * i / 24
        petal(a, 628, 150, 74, teal if i % 2 == 0 else coral, outline=gold, ow=3)
    d.ellipse((cx - 560, cy - 560, cx + 560, cy + 560), outline=cream + (220,), width=6)
    ring_dots(540, 36, 8, [cream, gold], phase=math.pi / 36)
    for i in range(16):
        a = math.tau * i / 16 + math.pi / 16
        petal(a, 470, 132, 86, violet if i % 2 == 0 else blue, outline=cream, ow=2)
    d.ellipse((cx - 380, cy - 380, cx + 380, cy + 380), outline=gold, width=10)
    for i in range(12):
        a = math.tau * i / 12
        petal(a, 300, 128, 96, gold if i % 2 == 0 else cream, outline=plum, ow=3)
    d.ellipse((cx - 210, cy - 210, cx + 210, cy + 210), outline=teal, width=8)
    for i in range(8):
        a = math.tau * i / 8 + math.pi / 8
        petal(a, 150, 118, 104, coral if i % 2 == 0 else teal, outline=cream, ow=3)
    # Centre rosette.
    ell(d, (cx - 128, cy - 128, cx + 128, cy + 128), fill=gold)
    ell(d, (cx - 96, cy - 96, cx + 96, cy + 96), fill=plum)
    for i in range(8):
        a = math.tau * i / 8
        x = cx + math.cos(a) * 58; y = cy + math.sin(a) * 58
        ell(d, (x - 26, y - 26, x + 26, y + 26), fill=[coral, teal, blue, violet][i % 4])
    ell(d, (cx - 34, cy - 34, cx + 34, cy + 34), fill=cream)
    ell(d, (cx - 14, cy - 14, cx + 14, cy + 14), fill=coral)
    # Scattered gold sparks in the outer field.
    star_field(d, r, 60, [gold, cream], r_min=2, r_max=5, four_ratio=0.8)
    return img


# ---------------------------------------------------------------------------
# 8. koi-pond — top-down teal water, ripples, lily pads, lotus, koi fish
# ---------------------------------------------------------------------------

def _koi(img: Image.Image, x: float, y: float, length: float, angle_deg: float,
         body: tuple[int, int, int], patches: list[tuple[float, float, float, tuple]],
         r: random.Random) -> None:
    """Draw a top-down koi on a rotated tile and composite it at (x, y)."""
    tile = int(length * 2.6)
    layer = Image.new("RGBA", (tile, tile), (0, 0, 0, 0))
    kd = ImageDraw.Draw(layer)
    c = tile / 2
    L = length
    # Forked tail (faces -x; head +x).
    kd.polygon([(c - L * 0.40, c), (c - L * 0.98, c - L * 0.36),
                (c - L * 0.78, c), (c - L * 0.98, c + L * 0.36)],
               fill=body + (235,))
    # Side fins.
    kd.polygon([(c - L * 0.05, c - L * 0.22), (c - L * 0.28, c - L * 0.52),
                (c + L * 0.12, c - L * 0.24)], fill=body + (210,))
    kd.polygon([(c - L * 0.05, c + L * 0.22), (c - L * 0.28, c + L * 0.52),
                (c + L * 0.12, c + L * 0.24)], fill=body + (210,))
    # Body.
    kd.ellipse((c - L * 0.52, c - L * 0.27, c + L * 0.52, c + L * 0.27),
               fill=body + (255,))
    # Colour patches (relative to centre, fractions of L).
    for px, py, pr, col in patches:
        kd.ellipse((c + px * L - pr * L, c + py * L - pr * L,
                    c + px * L + pr * L, c + py * L + pr * L), fill=col + (255,))
    # Head shading + eye.
    kd.ellipse((c + L * 0.30, c - L * 0.20, c + L * 0.52, c + L * 0.20),
               fill=tuple(max(0, v - 24) for v in body) + (255,))
    kd.ellipse((c + L * 0.38 - 7, c - L * 0.13 - 7, c + L * 0.38 + 7, c - L * 0.13 + 7),
               fill=(24, 20, 24, 255))
    kd.ellipse((c + L * 0.38 - 3, c - L * 0.13 - 4, c + L * 0.38 + 1, c - L * 0.13),
               fill=(255, 255, 255, 255))
    rotated = layer.rotate(angle_deg, resample=Image.Resampling.BICUBIC,
                           center=(c, c))
    img.alpha_composite(rotated, (int(x - c), int(y - c)))


@scene("koi-pond")
def _koi_pond(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x12, 0x4A, 0x48), (0x3F, 0xA7, 0xA0))
    d = ImageDraw.Draw(img)
    glow(img, S_ * 0.5, S_ * 0.45, 700, (0x6F, 0xD0, 0xC4), 60, blur_r=180)

    # Submerged pebbles.
    for _ in range(46):
        x = r.uniform(0, S_); y = r.uniform(0, S_); rad = r.uniform(10, 34)
        ell(d, (x - rad, y - rad * 0.7, x + rad, y + rad * 0.7),
            fill=r.choice([(0x2A, 0x6E, 0x6A), (0x1E, 0x5C, 0x58), (0x4A, 0x8E, 0x86)]) + (160,))

    # Ripple rings.
    for rx, ry, rr_ in [(0.30, 0.30, 120), (0.70, 0.62, 150), (0.45, 0.80, 100),
                        (0.82, 0.24, 90), (0.16, 0.72, 80)]:
        for k in range(3):
            rad = rr_ + k * 34
            d.ellipse((rx * S_ - rad, ry * S_ - rad * 0.72,
                       rx * S_ + rad, ry * S_ + rad * 0.72),
                      outline=(220, 250, 246, 70 - k * 18), width=4)

    # Koi (placed first so pads overlap naturally where needed).
    _koi(img, S_ * 0.30, S_ * 0.52, 300, -28, (0xF6, 0xF1, 0xE6),
         [(-0.12, -0.02, 0.20, (0xE8, 0x6A, 0x2C)), (0.18, 0.05, 0.14, (0xD2, 0x3B, 0x2E)),
          (-0.34, 0.06, 0.10, (0xE8, 0x6A, 0x2C))], r)
    _koi(img, S_ * 0.66, S_ * 0.34, 260, 148, (0xF2, 0xEE, 0xE2),
         [(0.05, 0.0, 0.22, (0xD2, 0x3B, 0x2E)), (-0.24, -0.04, 0.12, (0x2B, 0x26, 0x20))], r)
    _koi(img, S_ * 0.72, S_ * 0.74, 320, 32, (0xF8, 0xF4, 0xEA),
         [(-0.05, 0.02, 0.24, (0xE8, 0x74, 0x3B)), (0.26, -0.05, 0.12, (0xC0, 0x32, 0x28))], r)
    _koi(img, S_ * 0.22, S_ * 0.82, 220, -118, (0xF4, 0xEF, 0xE4),
         [(0.10, 0.0, 0.18, (0xE0, 0x5A, 0x2A)), (-0.28, 0.05, 0.10, (0x2B, 0x26, 0x20))], r)
    _koi(img, S_ * 0.50, S_ * 0.16, 200, 88, (0xF6, 0xF1, 0xE6),
         [(-0.02, 0.0, 0.18, (0xD2, 0x3B, 0x2E))], r)

    # Lily pads with a wedge notch + veins.
    def lily_pad(x, y, rad, col, notch):
        d.pieslice((x - rad, y - rad, x + rad, y + rad),
                   math.degrees(notch) + 24, math.degrees(notch) + 336, fill=col)
        d.arc((x - rad, y - rad, x + rad, y + rad),
              math.degrees(notch) + 24, math.degrees(notch) + 336,
              fill=(0x1E, 0x5C, 0x34), width=4)
        for a in range(0, 360, 30):
            if abs(((a - math.degrees(notch) + 180) % 360) - 180) < 26:
                continue
            ar = math.radians(a)
            d.line([(x, y), (x + math.cos(ar) * rad * 0.92, y + math.sin(ar) * rad * 0.92)],
                   fill=(0x2C, 0x6E, 0x40), width=3)

    pads = [(0.14, 0.24, 120, (0x3E, 0x8E, 0x52), 0.6),
            (0.86, 0.52, 140, (0x35, 0x80, 0x4A), 2.2),
            (0.42, 0.66, 104, (0x46, 0x9A, 0x58), 4.0),
            (0.88, 0.88, 118, (0x3E, 0x8E, 0x52), 5.2),
            (0.10, 0.52, 92, (0x46, 0x9A, 0x58), 1.4),
            (0.58, 0.92, 96, (0x35, 0x80, 0x4A), 3.1)]
    for px, py, pr, pc, pn in pads:
        lily_pad(px * S_, py * S_, pr, pc, pn)

    # Lotus flowers on two pads.
    def lotus(x, y, scale):
        for ring, (n, rad, petal_col) in enumerate([
            (8, 46, (0xF2, 0x8B, 0xB4)), (6, 30, (0xFF, 0xB3, 0xCE)), (5, 16, (0xFF, 0xD6, 0xE4))]):
            for i in range(n):
                a = math.tau * i / n + ring * 0.3
                px = x + math.cos(a) * rad * scale
                py = y + math.sin(a) * rad * scale * 0.8
                ell(d, (px - 20 * scale, py - 12 * scale, px + 20 * scale, py + 12 * scale),
                    fill=petal_col)
        ell(d, (x - 12 * scale, y - 12 * scale, x + 12 * scale, y + 12 * scale),
            fill=(0xF2, 0xC1, 0x4E))
    lotus(S_ * 0.86, S_ * 0.52, 1.1)
    lotus(S_ * 0.14, S_ * 0.24, 0.9)
    lotus(S_ * 0.58, S_ * 0.92, 0.8)
    # Small floating buds.
    for bx, by in [(0.36, 0.12), (0.94, 0.30), (0.06, 0.88)]:
        ell(d, (bx * S_ - 14, by * S_ - 20, bx * S_ + 14, by * S_ + 14), fill=(0xF2, 0x8B, 0xB4))
    return img


# ---------------------------------------------------------------------------
# 9. balloons — striped hot-air balloons over patchwork fields
# ---------------------------------------------------------------------------

def _balloon(img: Image.Image, x: float, y: float, R: float,
             stripes: list[tuple[int, int, int]], r: random.Random) -> None:
    d = ImageDraw.Draw(img)
    # Envelope on a layer, striped and masked to the envelope silhouette.
    env = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    ed = ImageDraw.Draw(env)
    box = (x - R, y - R * 1.12, x + R, y + R * 0.82)
    ed.ellipse(box, fill=stripes[0] + (255,))
    # Tapered lower skirt.
    ed.polygon([(x - R * 0.62, y + R * 0.55), (x + R * 0.62, y + R * 0.55),
                (x + R * 0.20, y + R * 0.92), (x - R * 0.20, y + R * 0.92)],
               fill=stripes[0] + (255,))
    # Vertical stripes.
    n = len(stripes)
    for i in range(n):
        x0 = x - R + (2 * R) * i / n
        x1 = x - R + (2 * R) * (i + 1) / n
        ed.rectangle((x0, y - R * 1.2, x1, y + R * 0.95), fill=stripes[i] + (255,))
    # Envelope mask = ellipse + skirt.
    mask = Image.new("L", (SIZE, SIZE), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse(box, fill=255)
    md.polygon([(x - R * 0.62, y + R * 0.55), (x + R * 0.62, y + R * 0.55),
                (x + R * 0.20, y + R * 0.92), (x - R * 0.20, y + R * 0.92)], fill=255)
    env = Image.composite(env, Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0)), mask)
    # Soft highlight.
    hl = new_layer(); hd = ImageDraw.Draw(hl)
    hd.ellipse((x - R * 0.62, y - R * 0.95, x - R * 0.05, y - R * 0.20),
               fill=(255, 255, 255, 70))
    hl = blurred(hl, 18)
    env.alpha_composite(hl)
    img.alpha_composite(env)
    d = ImageDraw.Draw(img)
    # Envelope outline + seam lines.
    d.ellipse(box, outline=(60, 44, 40, 180), width=4)
    for i in range(1, n):
        sx = x - R + (2 * R) * i / n
        d.arc((sx - R * 0.10, y - R * 1.10, sx + R * 0.10, y + R * 0.80),
              270, 90, fill=(60, 44, 40, 90), width=2)
    # Ropes + basket.
    by = y + R * 1.28
    bw, bh = R * 0.42, R * 0.34
    for sgn in (-1, 1):
        d.line([(x + sgn * R * 0.18, y + R * 0.86),
                (x + sgn * bw * 0.42, by - bh / 2)], fill=(70, 52, 38), width=4)
    rr(d, (x - bw / 2, by - bh / 2, x + bw / 2, by + bh / 2), 10,
       fill=(0x9C, 0x6B, 0x3F), outline=(0x5E, 0x3D, 0x24), width=3)
    for i in range(3):
        d.line([(x - bw / 2 + 6, by - bh / 2 + bh * (i + 1) / 4),
                (x + bw / 2 - 6, by - bh / 2 + bh * (i + 1) / 4)],
               fill=(0x6E, 0x4A, 0x2C), width=3)
    # Tiny passengers.
    for px in (-bw * 0.18, bw * 0.18):
        ell(d, (x + px - 9, by - bh / 2 - 16, x + px + 9, by - bh / 2 + 2),
            fill=(0x3A, 0x2A, 0x20))


@scene("balloons")
def _balloons(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x5F, 0xAE, 0xEC), (0xDF, 0xF3, 0xFF))
    d = ImageDraw.Draw(img)
    glow(img, S_ * 0.16, S_ * 0.14, 130, (255, 248, 214), 130, blur_r=50)
    ell(d, (S_ * 0.16 - 64, S_ * 0.14 - 64, S_ * 0.16 + 64, S_ * 0.14 + 64),
        fill=(255, 248, 214))
    for cx, cy, sc in [(0.50, 0.10, 70), (0.88, 0.16, 84), (0.34, 0.40, 54),
                       (0.62, 0.46, 46), (0.08, 0.30, 50)]:
        cloud(d, cx * S_, cy * S_, sc, color=(255, 255, 255), alpha=235)

    # Distant rolling hills.
    poly(d, [(0, S_ * 0.60), (0, S_ * 0.52), (S_ * 0.2, S_ * 0.46), (S_ * 0.45, S_ * 0.54),
             (S_ * 0.7, S_ * 0.47), (S_, S_ * 0.53), (S_, S_ * 0.62)], fill=(0x9C, 0xC8, 0x7E))
    poly(d, [(0, S_ * 0.66), (0, S_ * 0.58), (S_ * 0.25, S_ * 0.55), (S_ * 0.55, S_ * 0.60),
             (S_ * 0.8, S_ * 0.55), (S_, S_ * 0.60), (S_, S_ * 0.68)], fill=(0x7C, 0xB3, 0x5E))

    # Patchwork fields.
    field_colors = [(0x7C, 0xB3, 0x42), (0xE0, 0xC3, 0x4A), (0xD9, 0xA4, 0x41),
                    (0x9C, 0xC8, 0x6E), (0xC9, 0x8F, 0x3E), (0x6E, 0xA8, 0x4E)]
    rows = [(0.62, 0.74), (0.74, 0.86), (0.86, 1.0)]
    for ri, (y0f, y1f) in enumerate(rows):
        x = -20
        while x < S_:
            w = r.uniform(220, 420)
            col = r.choice(field_colors)
            d.polygon([(x, y0f * S_ + r.uniform(-10, 10)), (x + w, y0f * S_ + r.uniform(-10, 10)),
                       (x + w + r.uniform(-30, 30), y1f * S_), (x - r.uniform(0, 30), y1f * S_)],
                      fill=col)
            # Crop rows.
            for k in range(6):
                yy = y0f * S_ + (y1f - y0f) * S_ * (k + 1) / 7
                d.line([(x + 8, yy), (x + w - 8, yy + r.uniform(-3, 3))],
                       fill=tuple(max(0, c - 30) for c in col), width=3)
            x += w + 6
    # Hedgerows + trees + farmhouse.
    for hx, hy in [(0.30, 0.74), (0.66, 0.86), (0.12, 0.86), (0.88, 0.74)]:
        for _ in range(8):
            tx = hx * S_ + r.uniform(-90, 90); ty = hy * S_ + r.uniform(-10, 10)
            ell(d, (tx - 26, ty - 30, tx + 26, ty + 14), fill=(0x3E, 0x7A, 0x3E))
    hx, hy = S_ * 0.52, S_ * 0.70
    d.rectangle((hx - 70, hy - 56, hx + 70, hy + 30), fill=(0xF2, 0xE8, 0xD4))
    poly(d, [(hx - 86, hy - 52), (hx, hy - 116), (hx + 86, hy - 52)], fill=(0xC0, 0x32, 0x28))
    rr(d, (hx - 16, hy - 20, hx + 16, hy + 30), 6, fill=(0x6E, 0x44, 0x26))
    for wx in (-44, 44):
        rr(d, (hx + wx - 14, hy - 40, hx + wx + 14, hy - 12), 4, fill=(0xFF, 0xE0, 0x8A))
    # Winding road.
    d.line([(S_ * 0.40, S_), (S_ * 0.46, S_ * 0.90), (S_ * 0.40, S_ * 0.80),
            (S_ * 0.47, S_ * 0.70)], fill=(0xE8, 0xDC, 0xC4), width=34)

    # Balloons (back-to-front by size).
    _balloon(img, S_ * 0.14, S_ * 0.52, 70,
             [(0xF2, 0x8B, 0x3A), (0xF7, 0xF2, 0xE7), (0xE8, 0x6A, 0x2C)], r)
    _balloon(img, S_ * 0.86, S_ * 0.40, 92,
             [(0x3E, 0x8E, 0x52), (0xF7, 0xF2, 0xE7), (0x2E, 0x9E, 0x6B)], r)
    _balloon(img, S_ * 0.68, S_ * 0.20, 118,
             [(0x2F, 0x6F, 0xED), (0xFF, 0xD1, 0x66), (0x2F, 0x6F, 0xED),
              (0xF7, 0xF2, 0xE7), (0x2F, 0x6F, 0xED)], r)
    _balloon(img, S_ * 0.30, S_ * 0.28, 150,
             [(0xE0, 0x4A, 0x3C), (0xF7, 0xF2, 0xE7), (0xE0, 0x4A, 0x3C),
              (0xF2, 0xC1, 0x4E), (0xE0, 0x4A, 0x3C)], r)
    return img


# ---------------------------------------------------------------------------
# 10. snow-cabin — snowy woods, glowing cabin, snowman, falling snow
# ---------------------------------------------------------------------------

@scene("snow-cabin")
def _snow_cabin(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x9F, 0xC4, 0xE4), (0xEE, 0xF5, 0xFF))
    d = ImageDraw.Draw(img)
    # Soft winter sun.
    glow(img, S_ * 0.78, S_ * 0.16, 130, (255, 250, 230), 120, blur_r=60)
    ell(d, (S_ * 0.78 - 56, S_ * 0.16 - 56, S_ * 0.78 + 56, S_ * 0.16 + 56),
        fill=(255, 252, 240))

    # Distant snowy hills.
    poly(d, [(0, S_ * 0.62), (0, S_ * 0.52), (S_ * 0.25, S_ * 0.46), (S_ * 0.5, S_ * 0.54),
             (S_ * 0.75, S_ * 0.47), (S_, S_ * 0.53), (S_, S_ * 0.64)], fill=(0xDC, 0xEB, 0xF8))
    poly(d, [(0, S_ * 0.70), (0, S_ * 0.60), (S_ * 0.3, S_ * 0.56), (S_ * 0.6, S_ * 0.62),
             (S_ * 0.85, S_ * 0.57), (S_, S_ * 0.62), (S_, S_ * 0.72)], fill=(0xCF, 0xE2, 0xF4))

    # Snow-covered pines behind and at sides.
    for tx, th, col in [(0.08, 560, (0x2F, 0x5E, 0x46)), (0.20, 420, (0x35, 0x6B, 0x50)),
                        (0.90, 600, (0x2F, 0x5E, 0x46)), (0.78, 440, (0x35, 0x6B, 0x50)),
                        (0.66, 360, (0x3C, 0x74, 0x58)), (0.34, 340, (0x3C, 0x74, 0x58))]:
        pine(d, tx * S_, S_ * 0.86, th, color=col, snow=(0xF6, 0xFA, 0xFF))

    # Snow ground.
    poly(d, [(0, S_), (0, S_ * 0.74), (S_ * 0.3, S_ * 0.70), (S_ * 0.6, S_ * 0.74),
             (S_, S_ * 0.70), (S_, S_)], fill=(0xF4, 0xF8, 0xFF))
    for _ in range(40):
        x = r.uniform(0, S_); y = r.uniform(S_ * 0.76, S_)
        rad = r.uniform(30, 90)
        soft_ellipse(img, (x - rad, y - rad * 0.4, x + rad, y + rad * 0.4),
                     (0xC4, 0xD8, 0xEE), 60, blur_r=20)
        d = ImageDraw.Draw(img)

    # ---- Cabin (centre-left) ----
    cx, cy = S_ * 0.42, S_ * 0.66
    cw, ch = 420, 300
    x0, y0 = cx - cw / 2, cy - ch / 2 + 40
    x1, y1 = cx + cw / 2, cy + ch / 2 + 40
    # Log walls.
    d.rectangle((x0, y0, x1, y1), fill=(0x8B, 0x5A, 0x2B))
    for i in range(9):
        yy = y0 + 24 + i * (ch - 40) / 9
        d.line([(x0, yy), (x1, yy)], fill=(0x6E, 0x44, 0x20), width=6)
        d.line([(x0 + 6, yy + 4), (x1 - 6, yy + 4)], fill=(0xA0, 0x6E, 0x38), width=2)
    # Gable + snow roof.
    roof_peak = (cx, y0 - 190)
    poly(d, [(x0 - 40, y0 + 10), roof_peak, (x1 + 40, y0 + 10)], fill=(0x6E, 0x44, 0x20))
    # Thick snow on roof (white polygon slightly larger, rounded look via layers).
    poly(d, [(x0 - 58, y0 + 16), (cx, y0 - 214), (x1 + 58, y0 + 16),
             (x1 + 30, y0 + 34), (cx, y0 - 176), (x0 - 30, y0 + 34)], fill=(0xF8, 0xFC, 0xFF))
    for sx in range(int(x0 - 40), int(x1 + 60), 60):
        ell(d, (sx - 34, y0 + 6, sx + 34, y0 + 44), fill=(0xF8, 0xFC, 0xFF))
    # Chimney + smoke.
    d.rectangle((cx + 120, y0 - 150, cx + 180, y0 - 60), fill=(0x7A, 0x4A, 0x3A))
    d.rectangle((cx + 112, y0 - 162, cx + 188, y0 - 140), fill=(0x5E, 0x38, 0x2C))
    for i, (sxx, syy, sr) in enumerate([(150, -200, 34), (176, -250, 44), (150, -306, 52)]):
        soft_ellipse(img, (cx + sxx - sr, y0 + syy - sr, cx + sxx + sr, y0 + syy + sr),
                     (0xE8, 0xEE, 0xF6), 180 - i * 30, blur_r=14)
        d = ImageDraw.Draw(img)
    # Warm windows with glow.
    for wx in (cx - 120, cx + 120):
        glow(img, wx, y0 + 120, 90, (255, 200, 90), 150, blur_r=40)
        d = ImageDraw.Draw(img)
        rr(d, (wx - 52, y0 + 78, wx + 52, y0 + 162), 10, fill=(0xFF, 0xD7, 0x6A),
           outline=(0x4A, 0x2E, 0x1C), width=8)
        d.line([(wx, y0 + 82), (wx, y0 + 158)], fill=(0x4A, 0x2E, 0x1C), width=6)
        d.line([(wx - 48, y0 + 120), (wx + 48, y0 + 120)], fill=(0x4A, 0x2E, 0x1C), width=6)
        # Snow on window sill.
        rr(d, (wx - 60, y0 + 160, wx + 60, y0 + 178), 8, fill=(0xF8, 0xFC, 0xFF))
    # Door.
    rr(d, (cx - 44, y1 - 150, cx + 44, y1), 12, fill=(0x5E, 0x3A, 0x22),
       outline=(0x3E, 0x26, 0x16), width=6)
    ell(d, (cx + 22, y1 - 80, cx + 34, y1 - 68), fill=(0xF2, 0xC1, 0x4E))
    # Snow drift against cabin base.
    ell(d, (x0 - 60, y1 - 30, x1 + 60, y1 + 70), fill=(0xF8, 0xFC, 0xFF))

    # Footprint path to the door.
    for i in range(9):
        t = i / 8
        fx = cx + (S_ * 0.50 - cx) * t + (14 if i % 2 else -14)
        fy = y1 + 30 + (S_ - y1 - 40) * t
        ell(d, (fx - 12, fy - 7, fx + 12, fy + 7), fill=(0xB8, 0xCE, 0xE6))

    # Snowman on the right.
    smx, smy = S_ * 0.78, S_ * 0.80
    ell(d, (smx - 92, smy - 40, smx + 92, smy + 150), fill=(0xFB, 0xFD, 0xFF),
        outline=(0xD0, 0xE0, 0xF0), width=4)
    ell(d, (smx - 66, smy - 150, smx + 66, smy - 20), fill=(0xFB, 0xFD, 0xFF),
        outline=(0xD0, 0xE0, 0xF0), width=4)
    ell(d, (smx - 48, smy - 232, smx + 48, smy - 140), fill=(0xFB, 0xFD, 0xFF),
        outline=(0xD0, 0xE0, 0xF0), width=4)
    # Hat.
    rr(d, (smx - 52, smy - 268, smx + 52, smy - 236), 8, fill=(0x2B, 0x26, 0x20))
    rr(d, (smx - 70, smy - 244, smx + 70, smy - 226), 8, fill=(0x2B, 0x26, 0x20))
    # Face + scarf + buttons.
    for ex in (-18, 18):
        ell(d, (smx + ex - 6, smy - 196, smx + ex + 6, smy - 184), fill=(0x2B, 0x26, 0x20))
    poly(d, [(smx - 6, smy - 180), (smx + 34, smy - 172), (smx - 4, smy - 164)], fill=(0xE8, 0x83, 0x3A))
    rr(d, (smx - 52, smy - 150, smx + 52, smy - 128), 10, fill=(0xD2, 0x3B, 0x2E))
    d.line([(smx + 30, smy - 132), (smx + 44, smy -  60)], fill=(0xD2, 0x3B, 0x2E), width=16)
    for by in (smy - 60, smy + 10, smy + 80):
        ell(d, (smx - 8, by - 8, smx + 8, by + 8), fill=(0x2B, 0x26, 0x20))
    # Stick arms.
    d.line([(smx - 60, smy - 60), (smx - 150, smy - 120)], fill=(0x6E, 0x44, 0x26), width=8)
    d.line([(smx + 60, smy - 60), (smx + 150, smy - 110)], fill=(0x6E, 0x44, 0x26), width=8)

    # Fence with snow caps.
    for fx in range(int(S_ * 0.02), int(S_ * 0.30), 90):
        d.rectangle((fx, S_ * 0.86, fx + 16, S_ * 0.99), fill=(0x8B, 0x5A, 0x2B))
        rr(d, (fx - 6, S_ * 0.85, fx + 22, S_ * 0.88), 6, fill=(0xF8, 0xFC, 0xFF))
    d.line([(S_ * 0.02, S_ * 0.90), (S_ * 0.30, S_ * 0.90)], fill=(0x8B, 0x5A, 0x2B), width=10)

    # Falling snow across the whole canvas.
    for _ in range(320):
        x = r.uniform(0, S_); y = r.uniform(0, S_); rad = r.uniform(2, 7)
        d.ellipse((x - rad, y - rad, x + rad, y + rad),
                  fill=(255, 255, 255, r.randint(120, 240)))
    return img


# ---------------------------------------------------------------------------
# 11. color-field — bold abstract colour blocks, circles, arcs and grain
# ---------------------------------------------------------------------------

@scene("color-field")
def _color_field(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0xF3, 0xE9, 0xD8), (0xE7, 0xD3, 0xB8))
    d = ImageDraw.Draw(img)
    palette = [
        (0xE8, 0x6A, 0x5C), (0xE0, 0xA9, 0x3B), (0x2E, 0x9E, 0x8F),
        (0x2B, 0x3A, 0x67), (0xC4, 0x4B, 0x8E), (0x5A, 0xA9, 0xE6),
        (0x8A, 0x9A, 0x5B), (0xC9, 0x6F, 0x4A), (0x6B, 0x4A, 0x8C),
        (0xF7, 0xF2, 0xE7), (0x1F, 0x2A, 0x44), (0xEF, 0x8F, 0x5A),
    ]
    # Large soft-edged colour fields (blurred layers) first.
    fields = [
        ((0.02, 0.04, 0.46, 0.40), palette[3], 210, 26),
        ((0.52, 0.02, 0.99, 0.34), palette[0], 240, 30),
        ((0.06, 0.42, 0.44, 0.78), palette[2], 220, 26),
        ((0.50, 0.40, 0.98, 0.72), palette[1], 250, 30),
        ((0.10, 0.80, 0.52, 0.99), palette[4], 200, 24),
        ((0.58, 0.76, 0.99, 0.99), palette[5], 220, 26),
    ]
    for (x0f, y0f, x1f, y1f), col, rad, blur_r in fields:
        L = new_layer(); ld = ImageDraw.Draw(L)
        rr(ld, (x0f * S_, y0f * S_, x1f * S_, y1f * S_ if False else y1f * S_),
           rad, fill=col + (235,))
        composite(img, blurred(L, blur_r))
    d = ImageDraw.Draw(img)
    # Crisp overlapping blocks.
    crisp = [
        ((0.10, 0.10, 0.34, 0.30), palette[9], 40),
        ((0.60, 0.10, 0.90, 0.26), palette[10], 36),
        ((0.16, 0.50, 0.36, 0.68), palette[11], 44),
        ((0.62, 0.48, 0.88, 0.62), palette[9], 30),
        ((0.30, 0.84, 0.46, 0.96), palette[7], 26),
        ((0.70, 0.84, 0.92, 0.96), palette[3], 26),
    ]
    for box, col, rad in crisp:
        rr(d, (box[0] * S_, box[1] * S_, box[2] * S_, box[3] * S_ if False else box[3] * S_),
           rad, fill=col)
    # Bold circles and rings.
    circles = [
        (0.42, 0.24, 150, palette[1], True), (0.80, 0.52, 120, palette[4], False),
        (0.24, 0.62, 110, palette[3], True), (0.52, 0.60, 86, palette[0], False),
        (0.86, 0.86, 96, palette[2], True), (0.08, 0.90, 70, palette[5], False),
    ]
    for cx, cy, rad, col, ring in circles:
        if ring:
            d.ellipse((cx * S_ - rad, cy * S_ - rad, cx * S_ + rad, cy * S_ + rad),
                      outline=col, width=26)
        else:
            ell(d, (cx * S_ - rad, cy * S_ - rad, cx * S_ + rad, cy * S_ + rad), fill=col)
    # Sweeping arcs.
    for cx, cy, rad, col, w in [(0.50, 0.50, 560, palette[10], 18),
                                (0.50, 0.50, 470, palette[9], 12),
                                (0.50, 0.50, 640, palette[7], 14)]:
        d.arc((cx * S_ - rad, cy * S_ - rad, cx * S_ + rad, cy * S_ + rad),
              r.uniform(0, 60), r.uniform(200, 320), fill=col, width=w)
    # Diagonal stripe band.
    band = new_layer(); bd = ImageDraw.Draw(band)
    bd.polygon([(0, S_ * 0.62), (S_, S_ * 0.40), (S_, S_ * 0.47), (0, S_ * 0.69)],
               fill=palette[9] + (210,))
    composite(img, band)
    d = ImageDraw.Draw(img)
    # Grid of small swatches + grain.
    for i in range(12):
        for j in range(12):
            if r.random() < 0.30:
                x = (0.06 + i * 0.078) * S_; y = (0.06 + j * 0.078) * S_
                s = r.uniform(8, 20)
                d.rectangle((x, y, x + s, y + s), fill=r.choice(palette))
    for _ in range(2600):
        x = r.uniform(0, S_); y = r.uniform(0, S_)
        c = r.choice([(0, 0, 0, 14), (255, 255, 255, 16)])
        d.point((x, y), fill=c)
    return img


# ---------------------------------------------------------------------------
# 12. flower-meadow — sky, hills, dense wildflowers in depth, butterflies
# ---------------------------------------------------------------------------

@scene("flower-meadow")
def _flower_meadow(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x6F, 0xBC, 0xEE), (0xEA, 0xF8, 0xFF))
    d = ImageDraw.Draw(img)
    glow(img, S_ * 0.82, S_ * 0.14, 120, (255, 248, 214), 120, blur_r=50)
    ell(d, (S_ * 0.82 - 58, S_ * 0.14 - 58, S_ * 0.82 + 58, S_ * 0.14 + 58),
        fill=(255, 250, 224))
    for cx, cy, sc in [(0.18, 0.12, 70), (0.50, 0.08, 56), (0.36, 0.26, 48),
                       (0.90, 0.30, 60)]:
        cloud(d, cx * S_, cy * S_, sc, color=(255, 255, 255), alpha=235)

    # Distant hills + treeline.
    poly(d, [(0, S_ * 0.52), (0, S_ * 0.44), (S_ * 0.22, S_ * 0.38), (S_ * 0.48, S_ * 0.46),
             (S_ * 0.72, S_ * 0.40), (S_, S_ * 0.45), (S_, S_ * 0.54)], fill=(0x8F, 0xC4, 0x7A))
    for tx in range(0, S_, 70):
        th = r.uniform(40, 90)
        pine(d, tx + r.uniform(-20, 20), S_ * 0.50, th, color=r.choice(
            [(0x3E, 0x7A, 0x46), (0x4C, 0x8C, 0x50), (0x35, 0x6B, 0x40)]))
    # Meadow layers.
    poly(d, [(0, S_), (0, S_ * 0.52), (S_ * 0.3, S_ * 0.50), (S_ * 0.6, S_ * 0.54),
             (S_, S_ * 0.50), (S_, S_)], fill=(0x6F, 0xA8, 0x4E))
    poly(d, [(0, S_), (0, S_ * 0.66), (S_ * 0.35, S_ * 0.62), (S_ * 0.7, S_ * 0.68),
             (S_, S_ * 0.63), (S_, S_)], fill=(0x5C, 0x94, 0x40))
    poly(d, [(0, S_), (0, S_ * 0.82), (S_ * 0.4, S_ * 0.78), (S_ * 0.75, S_ * 0.84),
             (S_, S_ * 0.80), (S_, S_)], fill=(0x4A, 0x7E, 0x34))
    grass_blades(d, r, 320, 0.52, 1.0, [(0x7C, 0xBF, 0x6A), (0x8F, 0xCB, 0x78), (0x3E, 0x6B, 0x2E), (0x5C, 0x94, 0x40)],
                 h_min=14, h_max=48)

    # Distant fence.
    for fx in range(40, int(S_ * 0.9), 130):
        d.rectangle((fx, S_ * 0.56, fx + 12, S_ * 0.64), fill=(0x9C, 0x7A, 0x52))
    d.line([(20, S_ * 0.585), (S_ * 0.92, S_ * 0.585)], fill=(0x9C, 0x7A, 0x52), width=8)
    d.line([(20, S_ * 0.615), (S_ * 0.92, S_ * 0.615)], fill=(0x8A, 0x6A, 0x46), width=6)

    flower_kinds = ["daisy", "poppy", "lavender", "cornflower", "pink"]

    def flower(x, y, size, kind):
        stem_h = size * r.uniform(2.2, 3.4)
        d.line([(x, y), (x + r.uniform(-6, 6), y - stem_h)], fill=(0x2F, 0x6B, 0x34), width=max(2, int(size * 0.16)))
        hx, hy = x, y - stem_h
        if kind == "lavender":
            for i in range(7):
                yy = hy - i * size * 0.5
                for sgn in (-1, 1):
                    ell(d, (hx + sgn * size * 0.34 - size * 0.22, yy - size * 0.22,
                            hx + sgn * size * 0.34 + size * 0.22, yy + size * 0.22),
                        fill=r.choice([(0x8E, 0x6B, 0xE0), (0xA7, 0x8B, 0xF0), (0x7A, 0x55, 0xC4)]))
            return
        petal_colors = {
            "daisy": [(255, 255, 255), (250, 248, 240)],
            "poppy": [(0xE0, 0x3B, 0x2E), (0xF2, 0x5A, 0x3C)],
            "cornflower": [(0x4D, 0x96, 0xFF), (0x6F, 0xAE, 0xFF)],
            "pink": [(0xFF, 0x8F, 0xB0), (0xFF, 0xB3, 0xCE)],
        }[kind]
        n_petals = 6 if kind == "daisy" else 5
        pr = size * 0.62
        for i in range(n_petals):
            a = math.tau * i / n_petals + r.uniform(-0.1, 0.1)
            px = hx + math.cos(a) * pr
            py = hy + math.sin(a) * pr
            ell(d, (px - size * 0.42, py - size * 0.42, px + size * 0.42, py + size * 0.42),
                fill=r.choice(petal_colors))
        center_col = (0xF2, 0xC1, 0x4E) if kind == "daisy" else (0x3A, 0x24, 0x18)
        ell(d, (hx - size * 0.34, hy - size * 0.34, hx + size * 0.34, hy + size * 0.34),
            fill=center_col)

    # Flowers in depth: small/high first, large/low last.
    for _ in range(150):
        yf = r.uniform(0.56, 0.99)
        depth = (yf - 0.56) / 0.43
        size = r.uniform(7, 15) + depth * r.uniform(10, 26)
        x = r.uniform(0.02, 0.98) * S_
        kind = r.choice(flower_kinds)
        flower(x, yf * S_, size, kind)

    # Butterflies.
    for bx, by, bc in [(0.24, 0.34, (0xFF, 0xB3, 0x47)), (0.70, 0.30, (0x8E, 0x6B, 0xE0)),
                       (0.52, 0.42, (0x4D, 0x96, 0xFF)), (0.86, 0.46, (0xFF, 0x8F, 0xB0))]:
        s = r.uniform(1.0, 1.5)
        ell(d, (bx * S_ - 30 * s, by * S_ - 22 * s, bx * S_ - 4 * s, by * S_ + 16 * s), fill=bc)
        ell(d, (bx * S_ + 4 * s, by * S_ - 22 * s, bx * S_ + 30 * s, by * S_ + 16 * s), fill=bc)
        d.line([(bx * S_, by * S_ - 16 * s), (bx * S_, by * S_ + 20 * s)],
               fill=(0x2B, 0x26, 0x20), width=max(3, int(4 * s)))
    return img


# ---------------------------------------------------------------------------
# 13. ginger-cat — tabby cat portrait in a warm cosy room
# ---------------------------------------------------------------------------

@scene("ginger-cat")
def _ginger_cat(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0xF8, 0xEC, 0xD8), (0xE6, 0xCB, 0xA6))
    d = ImageDraw.Draw(img)

    # Floor / rug.
    d.rectangle((0, S_ * 0.80, S_, S_), fill=(0xD9, 0xB8, 0x8C))
    for i in range(9):
        y = S_ * 0.82 + i * 38
        d.line([(0, y), (S_, y + 10)], fill=(0xC4, 0x9E, 0x70), width=4)
    ell(d, (S_ * 0.5 - 420, S_ * 0.90 - 120, S_ * 0.5 + 420, S_ * 0.90 + 150),
        fill=(0xC9, 0x6F, 0x4A))
    ell(d, (S_ * 0.5 - 360, S_ * 0.90 - 96, S_ * 0.5 + 360, S_ * 0.90 + 126),
        outline=(0xF2, 0xD8, 0xB8), width=14)

    # Window top-left with sky + cross frame + curtain.
    wx0, wy0, wx1, wy1 = S_ * 0.06, S_ * 0.08, S_ * 0.34, S_ * 0.40
    rr(d, (wx0 - 18, wy0 - 18, wx1 + 18, wy1 + 18), 24, fill=(0x8B, 0x5A, 0x2B))
    ww, wh = int(wx1 - wx0), int(wy1 - wy0)
    sky = gradient((0x8F, 0xD4, 0xF2), (0xEA, 0xF8, 0xFF)).resize((ww, wh))
    img.paste(sky, (int(wx0), int(wy0)))
    d = ImageDraw.Draw(img)
    cloud(d, (wx0 + wx1) / 2 - 40, wy0 + 90, 40, color=(255, 255, 255), alpha=230)
    d.line([((wx0 + wx1) / 2, wy0), ((wx0 + wx1) / 2, wy1)], fill=(0x8B, 0x5A, 0x2B), width=14)
    d.line([(wx0, (wy0 + wy1) / 2), (wx1, (wy0 + wy1) / 2)], fill=(0x8B, 0x5A, 0x2B), width=14)
    # Curtains.
    poly(d, [(wx0 - 46, wy0 - 30), (wx0 + 26, wy0 - 30), (wx0 + 10, wy1 + 30), (wx0 - 52, wy1 + 30)],
         fill=(0xC4, 0x4B, 0x5E))
    poly(d, [(wx1 - 26, wy0 - 30), (wx1 + 46, wy0 - 30), (wx1 + 52, wy1 + 30), (wx1 - 10, wy1 + 30)],
         fill=(0xC4, 0x4B, 0x5E))

    # Shelf top-right with books + plant.
    sx0, sy = S_ * 0.62, S_ * 0.20
    d.rectangle((sx0, sy, S_ * 0.94, sy + 22), fill=(0x8B, 0x5A, 0x2B))
    book_cols = [(0x2F, 0x6F, 0xED), (0xD2, 0x3B, 0x2E), (0x2E, 0x9E, 0x6B),
                 (0xE0, 0xA9, 0x3B), (0x6B, 0x4A, 0x8C)]
    bx = sx0 + 14
    for i, bc in enumerate(book_cols):
        bw = r.uniform(26, 40); bh = r.uniform(90, 150)
        d.rectangle((bx, sy - bh, bx + bw, sy), fill=bc)
        d.line([(bx + 6, sy - bh + 12), (bx + 6, sy - 12)], fill=(255, 255, 255, 120), width=3)
        bx += bw + 8
    # Potted plant on shelf.
    px = S_ * 0.88
    rr(d, (px - 44, sy - 70, px + 44, sy), 12, fill=(0xC9, 0x6F, 0x4A))
    for a in range(-3, 4):
        d.line([(px, sy - 66), (px + a * 22, sy - 150 - abs(a) * -6)],
               fill=(0x2E, 0x9E, 0x6B), width=10)
        ell(d, (px + a * 22 - 26, sy - 170 - (3 - abs(a)) * 10,
                px + a * 22 + 26, sy - 120 - (3 - abs(a)) * 10), fill=(0x4E, 0x9A, 0x51))

    # Wall picture frame (centre-top behind cat) for extra detail.
    frx, fry = S_ * 0.50, S_ * 0.16
    rr(d, (frx - 110, fry - 80, frx + 110, fry + 80), 12, fill=(0x8B, 0x5A, 0x2B))
    rr(d, (frx - 92, fry - 62, frx + 92, fry + 62), 6, fill=(0xBF, 0xE3, 0xF2))
    poly(d, [(frx - 92, fry + 62), (frx - 20, fry - 10), (frx + 30, fry + 30),
             (frx + 92, fry - 30), (frx + 92, fry + 62)], fill=(0x6F, 0xA8, 0x4E))
    ell(d, (frx + 40 - 22, fry - 30 - 22, frx + 40 + 22, fry - 30 + 22), fill=(0xF6, 0xC1, 0x4E))

    # ---- Ginger tabby cat (centre) ----
    cx, cy = S_ * 0.50, S_ * 0.66
    orange = (0xE8, 0x8A, 0x3C)
    stripe = (0xB8, 0x5A, 0x20)
    cream = (0xFB, 0xF0, 0xDC)
    dark = (0x3A, 0x24, 0x18)
    # Curled tail around the right side of the body.
    for tx, ty, tr in [(cx + 150, cy + 150, 80), (cx + 250, cy + 120, 86),
                       (cx + 286, cy + 40, 74), (cx + 250, cy - 20, 60)]:
        ell(d, (tx - tr, ty - tr, tx + tr, ty + tr), fill=orange)
    ell(d, (cx + 214, cy - 70, cx + 296, cy + 8), fill=cream)  # tail tip
    # Body.
    ell(d, (cx - 175, cy - 120, cx + 175, cy + 230), fill=orange)
    # Tabby stripes on body.
    for i, sx in enumerate([-110, -60, 60, 110]):
        d.arc((cx + sx - 40, cy - 60, cx + sx + 40, cy + 180), 200, 340, fill=stripe, width=14)
    # Cream chest.
    ell(d, (cx - 80, cy - 40, cx + 80, cy + 210), fill=cream)
    # Front legs + paws.
    rr(d, (cx - 70, cy + 80, cx - 26, cy + 240), 24, fill=orange)
    rr(d, (cx + 26, cy + 80, cx + 70, cy + 240), 24, fill=orange)
    ell(d, (cx - 88, cy + 214, cx - 14, cy + 258), fill=cream)
    ell(d, (cx + 14, cy + 214, cx + 88, cy + 258), fill=cream)
    # Head.
    hy = cy - 236
    ell(d, (cx - 140, hy - 124, cx + 140, hy + 132), fill=orange)
    # Ears.
    for sgn in (-1, 1):
        ex = cx + sgn * 96
        poly(d, [(ex - 56, hy - 72), (ex + sgn * 12, hy - 244), (ex + 62, hy - 62)], fill=orange)
        poly(d, [(ex + sgn * 8, hy - 206), (ex + sgn * 14, hy - 240), (ex + 42, hy - 100)], fill=stripe)
        poly(d, [(ex - 28, hy - 86), (ex + sgn * 10, hy - 176), (ex + 32, hy - 82)], fill=(0xF2, 0xB8, 0xA0))
    # Forehead tabby M stripes.
    for mx in (-46, 0, 46):
        d.line([(cx + mx, hy - 118), (cx + mx * 0.6, hy - 66)], fill=stripe, width=12)
    # Cheek stripes.
    for sgn in (-1, 1):
        for k in range(3):
            d.line([(cx + sgn * 96, hy - 10 + k * 30),
                    (cx + sgn * 138, hy - 24 + k * 30)], fill=stripe, width=10)
    # White muzzle.
    ell(d, (cx - 96, hy + 20, cx - 6, hy + 128), fill=cream)
    ell(d, (cx + 6, hy + 20, cx + 96, hy + 128), fill=cream)
    ell(d, (cx - 52, hy + 52, cx + 52, hy + 132), fill=cream)
    # Big green eyes.
    for ex in (cx - 54, cx + 54):
        ell(d, (ex - 24, hy - 34, ex + 24, hy + 14), fill=(0x4E, 0x9A, 0x51), outline=dark, width=5)
        ell(d, (ex - 9, hy - 26, ex + 9, hy + 6), fill=dark)
        ell(d, (ex - 6, hy - 22, ex + 2, hy - 14), fill=(255, 255, 255))
    # Nose + mouth.
    poly(d, [(cx - 18, hy + 56), (cx + 18, hy + 56), (cx, hy + 80)], fill=(0xE0, 0x6A, 0x7A))
    d.line([(cx, hy + 78), (cx, hy + 100)], fill=dark, width=5)
    d.arc((cx - 36, hy + 86, cx, hy + 122), 10, 170, fill=dark, width=5)
    d.arc((cx, hy + 86, cx + 36, hy + 122), 10, 170, fill=dark, width=5)
    # Whiskers.
    for sgn in (-1, 1):
        for k, wy in enumerate((hy + 66, hy + 86, hy + 106)):
            d.line([(cx + sgn * 44, wy), (cx + sgn * 168, wy - 16 + k * 12)],
                   fill=(255, 255, 255, 230), width=4)

    # Yarn ball bottom-left with trailing strand.
    yx, yy = S_ * 0.16, S_ * 0.90
    ell(d, (yx - 70, yy - 70, yx + 70, yy + 70), fill=(0xD2, 0x3B, 0x2E))
    for a in range(0, 180, 24):
        d.arc((yx - 70, yy - 70, yx + 70, yy + 70), a, a + 120, fill=(0xF2, 0x8B, 0x7A), width=6)
    d.line([(yx + 60, yy + 40), (yx + 150, yy + 90), (yx + 230, yy + 60),
            (yx + 300, yy + 110)], fill=(0xD2, 0x3B, 0x2E), width=8)
    # Small plant pot bottom-right.
    px2, py2 = S_ * 0.88, S_ * 0.92
    rr(d, (px2 - 56, py2 - 60, px2 + 56, py2 + 60), 14, fill=(0x2F, 0x6F, 0xED))
    for a in range(-3, 4):
        d.line([(px2, py2 - 56), (px2 + a * 26, py2 - 170 + abs(a) * 14)],
               fill=(0x2E, 0x9E, 0x6B), width=12)
        ell(d, (px2 + a * 26 - 30, py2 - 190 + abs(a) * 14,
                px2 + a * 26 + 30, py2 - 130 + abs(a) * 14), fill=(0x4E, 0x9A, 0x51))
    return img


# ---------------------------------------------------------------------------
# 14. little-robot — friendly robot in a gear-filled workshop
# ---------------------------------------------------------------------------

def _gear(d: ImageDraw.ImageDraw, x: float, y: float, r: float,
          color, teeth: int = 12, width: int = 6) -> None:
    for i in range(teeth):
        a = math.tau * i / teeth
        tx = x + math.cos(a) * r
        ty = y + math.sin(a) * r
        rr(d, (tx - r * 0.10, ty - r * 0.10, tx + r * 0.10, ty + r * 0.10),
           r * 0.05, fill=color)
    d.ellipse((x - r * 0.82, y - r * 0.82, x + r * 0.82, y + r * 0.82),
              outline=color, width=width)
    d.ellipse((x - r * 0.30, y - r * 0.30, x + r * 0.30, y + r * 0.30), fill=color)


@scene("little-robot")
def _little_robot(r: random.Random) -> Image.Image:
    S_ = SIZE
    img = base_canvas((0x14, 0x1E, 0x38), (0x33, 0x52, 0x7E))
    d = ImageDraw.Draw(img)

    # Big circular window with stars behind the robot (upper centre).
    wx, wy, wr = S_ * 0.50, S_ * 0.30, 300
    ell(d, (wx - wr - 26, wy - wr - 26, wx + wr + 26, wy + wr + 26), fill=(0x0E, 0x16, 0x2C))
    win = gradient((0x0A, 0x10, 0x28), (0x24, 0x3A, 0x66)).convert("RGBA")
    mask = Image.new("L", (int(wr * 2), int(wr * 2)), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, wr * 2, wr * 2), fill=255)
    img.paste(win.resize((int(wr * 2), int(wr * 2))), (int(wx - wr), int(wy - wr)), mask)
    d = ImageDraw.Draw(img)
    for _ in range(60):
        a = r.uniform(0, math.tau); rr_ = r.uniform(0, wr * 0.9)
        sx = wx + math.cos(a) * rr_; sy = wy + math.sin(a) * rr_
        star4(d, sx, sy, r.uniform(3, 8), r.choice([(255, 255, 255), (200, 220, 255)]))
    ell(d, (wx + 90 - 40, wy - 70 - 40, wx + 90 + 40, wy - 70 + 40), fill=(0xE8, 0xC8, 0x8A))
    d.ellipse((wx - wr - 26, wy - wr - 26, wx + wr + 26, wy + wr + 26),
              outline=(0x8A, 0xA4, 0xC8), width=18)
    d.line([(wx - wr, wy), (wx + wr, wy)], fill=(0x8A, 0xA4, 0xC8), width=10)
    d.line([(wx, wy - wr), (wx, wy + wr)], fill=(0x8A, 0xA4, 0xC8), width=10)

    # Wall gears and panels.
    _gear(d, S_ * 0.14, S_ * 0.20, 90, (0x4A, 0x64, 0x90), teeth=14, width=10)
    _gear(d, S_ * 0.88, S_ * 0.18, 70, (0x5A, 0x74, 0xA0), teeth=12, width=8)
    _gear(d, S_ * 0.10, S_ * 0.52, 56, (0x3A, 0x52, 0x78), teeth=10, width=7)
    _gear(d, S_ * 0.92, S_ * 0.55, 64, (0x4A, 0x64, 0x90), teeth=12, width=8)
    # Shelves with boxes / screens on both sides.
    for syf in (0.62, 0.78):
        d.rectangle((S_ * 0.03, S_ * syf, S_ * 0.26, S_ * syf + 18), fill=(0x6E, 0x84, 0xA8))
        d.rectangle((S_ * 0.74, S_ * syf, S_ * 0.97, S_ * syf + 18), fill=(0x6E, 0x84, 0xA8))
    for bx, by, bc in [(0.08, 0.62, (0xE0, 0xA9, 0x3B)), (0.18, 0.62, (0x2E, 0x9E, 0x6B)),
                       (0.80, 0.62, (0xD2, 0x3B, 0x2E)), (0.90, 0.62, (0x2F, 0x6F, 0xED)),
                       (0.10, 0.78, (0x9B, 0x5D, 0xE5)), (0.86, 0.78, (0xE8, 0x83, 0x3A))]:
        rr(d, (bx * S_ - 44, by * S_ - 70, bx * S_ + 44, by * S_), 10, fill=bc)
        d.line([(bx * S_ - 44, by * S_ - 40), (bx * S_ + 44, by * S_ - 40)],
               fill=(0, 0, 0, 60), width=4)
    # Monitor with gauges on the left shelf area.
    rr(d, (S_ * 0.06, S_ * 0.40, S_ * 0.24, S_ * 0.56), 14, fill=(0x10, 0x18, 0x2C),
       outline=(0x8A, 0xA4, 0xC8), width=6)
    for i, gc in enumerate([(0x2E, 0xC4, 0xB6), (0x4D, 0x96, 0xFF), (0xE0, 0xA9, 0x3B)]):
        d.arc((S_ * 0.08 + i * 60 - 22, S_ * 0.42 - 0, S_ * 0.08 + i * 60 + 22, S_ * 0.50),
              200, 340, fill=gc, width=6)

    # Floor with perspective grid.
    d.rectangle((0, S_ * 0.86, S_, S_), fill=(0x1B, 0x2A, 0x44))
    for i in range(9):
        y = S_ * 0.86 + i * (S_ * 0.14) / 8
        d.line([(0, y), (S_, y)], fill=(0x3A, 0x52, 0x78), width=3)
    for i in range(-6, 7):
        d.line([(S_ * 0.5 + i * 60, S_ * 0.86), (S_ * 0.5 + i * 260, S_)],
               fill=(0x3A, 0x52, 0x78), width=3)

    # ---- Robot (centre) ----
    rx, ry = S_ * 0.50, S_ * 0.60
    metal = (0xC9, 0xD6, 0xE2)
    metal_d = (0x8A, 0x9E, 0xB4)
    metal_dd = (0x5E, 0x72, 0x8C)
    cyan = (0x38, 0xBD, 0xF8)
    yellow = (0xF2, 0xC1, 0x4E)
    # Shadow.
    soft_ellipse(img, (rx - 220, ry + 330, rx + 220, ry + 400), (0, 0, 0), 120, blur_r=30)
    d = ImageDraw.Draw(img)
    # Legs + feet.
    rr(d, (rx - 110, ry + 220, rx - 40, ry + 340), 26, fill=metal_d)
    rr(d, (rx + 40, ry + 220, rx + 110, ry + 340), 26, fill=metal_d)
    rr(d, (rx - 150, ry + 320, rx - 20, ry + 380), 26, fill=metal_dd)
    rr(d, (rx + 20, ry + 320, rx + 150, ry + 380), 26, fill=metal_dd)
    # Arms with claw hands.
    rr(d, (rx - 250, ry - 40, rx - 180, ry + 200), 34, fill=metal_d)
    rr(d, (rx + 180, ry - 40, rx + 250, ry + 200), 34, fill=metal_d)
    for sgn in (-1, 1):
        hx = rx + sgn * 215; hy = ry + 220
        ell(d, (hx - 44, hy - 40, hx + 44, hy + 40), fill=metal)
        for c in (-1, 1):
            rr(d, (hx + c * 18 - 12, hy + 20, hx + c * 18 + 12, hy + 78), 10, fill=metal_dd)
    # Body.
    rr(d, (rx - 180, ry - 60, rx + 180, ry + 250), 56, fill=metal, outline=metal_dd, width=8)
    rr(d, (rx - 140, ry - 20, rx + 140, ry + 150), 34, fill=(0xE4, 0xEC, 0xF4))
    # Chest screen with a glowing heart / waveform.
    rr(d, (rx - 104, ry + 10, rx + 104, ry + 110), 20, fill=(0x10, 0x1C, 0x30),
       outline=metal_dd, width=6)
    glow(img, rx, ry + 60, 80, cyan, 90, blur_r=30)
    d = ImageDraw.Draw(img)
    # Heart on the screen.
    hx, hy = rx, ry + 58
    ell(d, (hx - 34, hy - 26, hx + 4, hy + 12), fill=cyan)
    ell(d, (hx - 4, hy - 26, hx + 34, hy + 12), fill=cyan)
    poly(d, [(hx - 32, hy - 6), (hx + 32, hy - 6), (hx, hy + 40)], fill=cyan)
    # Buttons.
    for i, bc in enumerate([(0xE0, 0x4A, 0x3C), yellow, (0x2E, 0x9E, 0x6B)]):
        ell(d, (rx - 70 + i * 70 - 18, ry + 170 - 18, rx - 70 + i * 70 + 18, ry + 170 + 18), fill=bc)
    # Neck.
    rr(d, (rx - 50, ry - 110, rx + 50, ry - 50), 16, fill=metal_dd)
    # Head.
    hr = (rx - 150, ry - 330, rx + 150, ry - 100)
    rr(d, hr, 52, fill=metal, outline=metal_dd, width=8)
    # Ear pods.
    rr(d, (rx - 186, ry - 270, rx - 150, ry - 170), 18, fill=yellow)
    rr(d, (rx + 150, ry - 270, rx + 186, ry - 170), 18, fill=yellow)
    # Face screen.
    rr(d, (rx - 118, ry - 292, rx + 118, ry - 150), 34, fill=(0x10, 0x1C, 0x30))
    glow(img, rx - 52, ry - 224, 46, cyan, 160, blur_r=24)
    glow(img, rx + 52, ry - 224, 46, cyan, 160, blur_r=24)
    d = ImageDraw.Draw(img)
    # Eyes.
    rr(d, (rx - 84, ry - 252, rx - 24, ry -  200), 26, fill=cyan)
    rr(d, (rx + 24, ry - 252, rx + 84, ry - 200), 26, fill=cyan)
    rr(d, (rx - 70, ry - 244, rx - 44, ry - 214), 12, fill=(0xE8, 0xFA, 0xFF))
    rr(d, (rx + 38, ry - 244, rx + 64, ry - 214), 12, fill=(0xE8, 0xFA, 0xFF))
    # Smile grille.
    for i in range(5):
        d.line([(rx - 44 + i * 22, ry - 182), (rx - 44 + i * 22, ry - 168)],
               fill=cyan, width=6)
    # Antenna with glowing ball.
    d.line([(rx, ry - 330), (rx, ry - 400)], fill=metal_dd, width=10)
    glow(img, rx, ry - 414, 44, (0xFF, 0x6B, 0x6B), 180, blur_r=26)
    ell(d, (rx - 22, ry - 436, rx + 22, ry - 392), fill=(0xFF, 0x6B, 0x6B), outline=metal_dd, width=4)

    # Floating sparks / bolts around the robot.
    for _ in range(40):
        x = r.uniform(0.04, 0.96) * S_; y = r.uniform(0.05, 0.95) * S_
        if 0.30 < x / S_ < 0.70 and 0.25 < y / S_ < 0.85:
            continue
        star4(d, x, y, r.uniform(4, 12), r.choice([cyan, yellow, (0xFF, 0xFF, 0xFF)]))
    return img


# __SCENES__






def main(argv: list[str] | None = None) -> int:
    import sys
    argv = sys.argv[1:] if argv is None else argv
    if "--list" in argv:
        for sid in SCENE_IDS:
            print(sid)
        return 0
    out = output_dir()
    failures: list[str] = []
    total = 0
    for index, sid in enumerate(SCENE_IDS):
        fn = SCENE_FNS.get(sid)
        if fn is None:
            failures.append(f"{sid}: no scene renderer registered")
            continue
        img = fn(rng_for(index))
        target = out / f"{sid}.jpg"
        write_jpeg(img, target)
        size = target.stat().st_size
        total += size
        print(f"[art] {sid:20s} -> {target.name} {SIZE}x{SIZE} q{JPEG_QUALITY} "
              f"{size // 1024} KiB")
    if failures:
        for f in failures:
            print(f"[FAIL] {f}", file=__import__("sys").stderr)
        return 1
    print(f"[art] wrote {len(SCENE_IDS)} original scenes, total {total / 1024 / 1024:.2f} MiB")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
