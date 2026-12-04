#!/usr/bin/env python3
"""Generate the four ORIGINAL built-in puzzle pictures for SpatialPuzzle (WP5).

Reproducibility
----------------
All four artworks are generated from a fixed random seed (``SEED = 20261204``)
with deterministic per-pixel math and a seeded ``random.Random`` stream. Running
this script twice produces byte-for-byte equivalent JPEGs (Pillow's JPEG encoder
is deterministic for fixed input and fixed quality settings). The script uses
only Pillow (plus the Python standard library); run it with:

    uv run --with pillow python3 tools/gen_puzzle_art.py

or, if Pillow is already installed for the interpreter:

    python3 tools/gen_puzzle_art.py

Outputs (1536x1536 JPEG, the four ``*`` ids of ``gallery.json``):

* ``ripple-cyan.jpg``       - cyan-blue concentric sine ripples (#2F6FED/#38BDF8)
* ``wood-rings.jpg``        - warm wood annual rings (#B07A45/#E0A93B)
* ``pine-grid.jpg``         - pine-green rounded square grid (#2E9E6B family)
* ``violet-gold-orbit.jpg`` - deep-purple sky with gold orbital rings

These four works are original to this project and are released under the MIT
license together with the product code (see ASSET_CREDITS.md). They are then
normalized by ``tools/build_gallery.py`` (center square crop -> 1536 ->
JPEG q85) into the final packaged assets.

The script never contains machine-specific absolute paths: the repository root
is derived from this file's location.
"""

from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

SEED = 20261204
SIZE = 1536
JPEG_QUALITY = 92

# Brand palette from SPEC section 5.1 / tokens/PuzzleTokens.kt.
PUZZLE_BLUE = (0x2F, 0x6F, 0xED)   # #2F6FED
CYAN = (0x38, 0xBD, 0xF8)           # #38BDF8
WOOD_BROWN = (0xB0, 0x7A, 0x45)     # #B07A45
WOOD_GOLD = (0xE0, 0xA9, 0x3B)      # #E0A93B
PINE = (0x2E, 0x9E, 0x6B)           # #2E9E6B
DEEP_PURPLE = (0x1B, 0x0E, 0x33)
PURPLE_MID = (0x3B, 0x1F, 0x5E)
GOLD = (0xE0, 0xA9, 0x3B)
GOLD_LIGHT = (0xF2, 0xD0, 0x7A)


def repo_root() -> Path:
    return Path(__file__).resolve().parent.parent


def output_dir() -> Path:
    path = repo_root() / "app" / "src" / "main" / "assets" / "gallery"
    path.mkdir(parents=True, exist_ok=True)
    return path


def clamp_byte(value: float) -> int:
    return max(0, min(255, int(value + 0.5)))


def mix(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        clamp_byte(a[0] + (b[0] - a[0]) * t),
        clamp_byte(a[1] + (b[1] - a[1]) * t),
        clamp_byte(a[2] + (b[2] - a[2]) * t),
    )


def hash01(x: int, y: int, seed: int) -> float:
    """Deterministic integer hash -> [0, 1) grain noise (no random stream)."""
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    n = n ^ (n >> 16)
    return (n & 0xFFFF) / 65536.0


def write_jpeg(img: Image.Image, path: Path) -> None:
    img.convert("RGB").save(path, "JPEG", quality=JPEG_QUALITY, subsampling=2)


# ---------------------------------------------------------------------------
# 1. ripple-cyan: concentric sine ripples in the puzzle-blue / cyan family
# ---------------------------------------------------------------------------

def gen_ripple_cyan() -> Image.Image:
    s = SIZE
    cx, cy = s * 0.50, s * 0.46
    buf = bytearray(s * s * 3)
    out = 0
    max_d = math.hypot(s * 0.5, s * 0.5)
    for y in range(s):
        dy = y - cy
        for x in range(s):
            dx = x - cx
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            # Concentric phase with a small deterministic angular wobble so the
            # rings feel like water rather than a perfect target graphic.
            phase = (
                d * 0.052
                + 2.1 * math.sin(ang * 3.0 + 0.7)
                + 0.9 * math.sin(ang * 7.0 + 2.0)
            )
            wave = 0.5 + 0.5 * math.sin(phase)
            crest = max(0.0, math.sin(phase)) ** 7
            radial = 1.0 - min(1.0, d / max_d)
            t = 0.18 + 0.52 * wave + 0.30 * radial
            r, g, b = mix(PUZZLE_BLUE, CYAN, t)
            # Bright cyan-white crests + soft central glow.
            glow = max(0.0, 1.0 - d / (s * 0.22)) ** 2
            lift = crest * 46 + glow * 26 + (hash01(x, y, SEED + 1) - 0.5) * 7
            buf[out] = clamp_byte(r + lift)
            buf[out + 1] = clamp_byte(g + lift)
            buf[out + 2] = clamp_byte(b + lift + crest * 10)
            out += 3
    img = Image.frombytes("RGB", (s, s), bytes(buf))
    draw = ImageDraw.Draw(img, "RGBA")
    # A few crisp ripple crest strokes reinforce the concentric reading.
    rng = random.Random(SEED + 2)
    for i in range(9):
        radius = 120 + i * 68 + rng.randint(-10, 10)
        alpha = 60 + (i % 3) * 26
        draw.ellipse(
            (cx - radius, cy - radius, cx + radius, cy + radius),
            outline=(220, 244, 255, alpha),
            width=3 if i % 2 else 5,
        )
    return img


# ---------------------------------------------------------------------------
# 2. wood-rings: warm wood annual rings with deterministic distortion
# ---------------------------------------------------------------------------

def gen_wood_rings() -> Image.Image:
    s = SIZE
    px, py = s * 0.42, s * 0.56  # off-center pith, like a real log cross-section
    dark = (0x7A, 0x4E, 0x26)
    buf = bytearray(s * s * 3)
    out = 0
    for y in range(s):
        dy = y - py
        for x in range(s):
            dx = x - px
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            # Ring radius distorted by low-frequency angular harmonics.
            distortion = (
                15.0 * math.sin(3.0 * ang + 1.3)
                + 8.0 * math.sin(5.0 * ang + 0.4)
                + 5.0 * math.sin(9.0 * ang + 2.1)
            )
            rr = d + distortion
            ring = math.sin(rr * 0.046)
            fine = math.sin(rr * 0.115 + 1.7)
            t = 0.30 + 0.42 * (0.5 + 0.5 * ring) + 0.18 * (0.5 + 0.5 * fine)
            r, g, b = mix(dark, WOOD_BROWN, min(1.0, t))
            r, g, b = mix((r, g, b), WOOD_GOLD, 0.22 * (0.5 + 0.5 * fine))
            # Dark late-wood lines at ring crests.
            if ring > 0.86:
                k = (ring - 0.86) / 0.14 * 0.45
                r, g, b = mix((r, g, b), dark, k)
            # Fine grain noise + faint longitudinal streaks.
            grain = (hash01(x // 2, y // 2, SEED + 3) - 0.5) * 13
            streak = math.sin(y * 0.85 + math.sin(x * 0.018) * 3.0) * 3.5
            buf[out] = clamp_byte(r + grain + streak)
            buf[out + 1] = clamp_byte(g + grain * 0.8 + streak)
            buf[out + 2] = clamp_byte(b + grain * 0.5)
            out += 3
    img = Image.frombytes("RGB", (s, s), bytes(buf))
    draw = ImageDraw.Draw(img, "RGBA")
    rng = random.Random(SEED + 4)
    # Radial checks (cracks) from the pith.
    for _ in range(5):
        a = rng.uniform(0, math.tau)
        length = rng.uniform(260, 620)
        x2 = px + math.cos(a) * length
        y2 = py + math.sin(a) * length
        draw.line((px, py, x2, y2), fill=(74, 44, 20, 90), width=rng.choice([2, 3, 4]))
    # Pith knot.
    draw.ellipse((px - 26, py - 22, px + 26, py + 22), fill=(96, 58, 28, 235))
    draw.ellipse((px - 10, py - 8, px + 10, py + 8), fill=(64, 38, 18, 255))
    return img


# ---------------------------------------------------------------------------
# 3. pine-grid: rounded pine-green squares in a deterministic tiled grid
# ---------------------------------------------------------------------------

def gen_pine_grid() -> Image.Image:
    s = SIZE
    img = Image.new("RGB", (s, s), (0x12, 0x52, 0x38))
    draw = ImageDraw.Draw(img, "RGBA")
    # Vertical deep-pine gradient background (band fills, cheap and smooth).
    top = (0x1B, 0x6E, 0x4C)
    bottom = (0x0E, 0x46, 0x30)
    for y in range(s):
        draw.line((0, y, s, y), fill=mix(top, bottom, y / s))

    rng = random.Random(SEED + 5)
    greens = [
        (0x2E, 0x9E, 0x6B),  # #2E9E6B brand pine
        (0x1F, 0x7A, 0x52),
        (0x3F, 0xAE, 0x7C),
        (0x57, 0xC4, 0x91),
        (0x7A, 0xD4, 0xA8),
        (0x27, 0x8A, 0x5E),
    ]
    cols = 9
    margin = 78
    gap = 26
    tile = (s - 2 * margin - (cols - 1) * gap) / cols
    radius = tile * 0.20

    for row in range(cols):
        for col in range(cols):
            x0 = margin + col * (tile + gap)
            y0 = margin + row * (tile + gap)
            x1 = x0 + tile
            y1 = y0 + tile
            color = greens[rng.randrange(len(greens))]
            # Soft warm-dark drop shadow (no pure black).
            draw.rounded_rectangle(
                (x0 + 5, y0 + 8, x1 + 5, y1 + 8),
                radius=radius,
                fill=(10, 40, 28, 110),
            )
            # Tile body with a subtle vertical shade.
            draw.rounded_rectangle((x0, y0, x1, y1), radius=radius, fill=color + (255,))
            shade = mix(color, (0x0C, 0x3A, 0x28), 0.22)
            draw.rounded_rectangle(
                (x0, y0 + tile * 0.52, x1, y1),
                radius=radius,
                fill=shade + (70,),
            )
            # Top-left glass highlight.
            draw.rounded_rectangle(
                (x0 + tile * 0.10, y0 + tile * 0.08, x1 - tile * 0.10, y0 + tile * 0.30),
                radius=radius * 0.55,
                fill=(255, 255, 255, 46),
            )
            # Deterministic inner motif: some tiles carry a smaller rounded
            # square or a dot, giving slices readable detail at every grid n.
            motif = rng.randrange(3)
            if motif == 0:
                inset = tile * 0.30
                draw.rounded_rectangle(
                    (x0 + inset, y0 + inset, x1 - inset, y1 - inset),
                    radius=radius * 0.5,
                    outline=(247, 242, 231, 150),
                    width=max(3, int(tile * 0.045)),
                )
            elif motif == 1:
                cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
                rr = tile * 0.13
                draw.ellipse((cx - rr, cy - rr, cx + rr, cy + rr), fill=(247, 242, 231, 170))
            else:
                inset = tile * 0.34
                draw.rounded_rectangle(
                    (x0 + inset, y0 + inset, x1 - inset, y1 - inset),
                    radius=radius * 0.4,
                    fill=mix(color, (0xF7, 0xF2, 0xE7), 0.35) + (200,),
                )
    return img


# ---------------------------------------------------------------------------
# 4. violet-gold-orbit: deep purple sky + gold orbital rings and stars
# ---------------------------------------------------------------------------

def radial_glow(diameter: int, color: tuple[int, int, int], max_alpha: int, power: float = 2.2) -> Image.Image:
    """Smooth radial glow RGBA patch: alpha falls off from ``max_alpha`` at the
    center to 0 at the edge (per-pixel, deterministic)."""
    half = diameter / 2.0
    buf = bytearray(diameter * diameter * 4)
    o = 0
    for y in range(diameter):
        dy = (y + 0.5 - half) / half
        for x in range(diameter):
            dx = (x + 0.5 - half) / half
            r = min(1.0, math.hypot(dx, dy))
            alpha = int(max_alpha * (1.0 - r) ** power)
            buf[o] = color[0]
            buf[o + 1] = color[1]
            buf[o + 2] = color[2]
            buf[o + 3] = alpha
            o += 4
    return Image.frombytes("RGBA", (diameter, diameter), bytes(buf))


def gen_violet_gold_orbit() -> Image.Image:
    s = SIZE
    img = Image.new("RGB", (s, s), DEEP_PURPLE)
    # Radial-ish purple glow behind the central planet (per-pixel gradient).
    buf = bytearray(s * s * 3)
    out = 0
    cx, cy = s * 0.5, s * 0.5
    max_d = math.hypot(s * 0.5, s * 0.5)
    for y in range(s):
        for x in range(s):
            d = math.hypot(x - cx, y - cy) / max_d
            t = max(0.0, 1.0 - d) ** 1.6
            r, g, b = mix(DEEP_PURPLE, PURPLE_MID, t)
            grain = (hash01(x, y, SEED + 6) - 0.5) * 6
            buf[out] = clamp_byte(r + grain)
            buf[out + 1] = clamp_byte(g + grain)
            buf[out + 2] = clamp_byte(b + grain + 4)
            out += 3
    img = Image.frombytes("RGB", (s, s), bytes(buf)).convert("RGBA")

    rng = random.Random(SEED + 7)

    # Star field on its own transparent layer (alpha replaces transparent, fine).
    stars = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    sd = ImageDraw.Draw(stars, "RGBA")
    for _ in range(260):
        x = rng.randrange(s)
        y = rng.randrange(s)
        r = rng.choice([1, 1, 1, 2, 2, 3])
        alpha = rng.randint(120, 235)
        tint = rng.choice([(255, 255, 255), GOLD_LIGHT, (214, 196, 255)])
        sd.ellipse((x - r, y - r, x + r, y + r), fill=tint + (alpha,))
    for _ in range(14):  # four-point sparkles
        x = rng.randrange(80, s - 80)
        y = rng.randrange(80, s - 80)
        length = rng.randint(10, 26)
        sd.line((x - length, y, x + length, y), fill=GOLD_LIGHT + (190,), width=2)
        sd.line((x, y - length, x, y + length), fill=GOLD_LIGHT + (190,), width=2)
    img.alpha_composite(stars)

    # Orbital ellipses: each orbit is drawn on its own layer (halo + main +
    # bright core strokes) then rotated and alpha-composited for true blending.
    orbit_specs = []
    for i in range(7):
        rx = 190 + i * 82 + rng.randint(-14, 14)
        ry = rx * rng.uniform(0.30, 0.52)
        angle = rng.uniform(-0.9, 0.9)
        width = rng.choice([3, 4, 5, 7])
        alpha = rng.randint(170, 235)
        color = rng.choice([GOLD, GOLD_LIGHT, (0xC9, 0x93, 0x2B)])
        orbit_specs.append((rx, ry, angle, width, alpha, color))
        ol = Image.new("RGBA", (s, s), (0, 0, 0, 0))
        od = ImageDraw.Draw(ol, "RGBA")
        box = (cx - rx, cy - ry, cx + rx, cy + ry)
        # Soft wide halo.
        od.ellipse(box, outline=color + (max(24, alpha // 6),), width=width + 12)
        # Main orbit stroke.
        od.ellipse(box, outline=color + (alpha,), width=width)
        # Bright thin core.
        od.ellipse(box, outline=GOLD_LIGHT + (min(255, alpha + 20),), width=max(1, width // 3))
        rotated = ol.rotate(math.degrees(angle), resample=Image.BICUBIC, center=(cx, cy))
        img.alpha_composite(rotated)

    # Smooth central gold glow (behind the planet).
    glow_d = 620
    glow = radial_glow(glow_d, GOLD, max_alpha=150, power=2.1)
    img.alpha_composite(glow, (int(cx - glow_d / 2), int(cy - glow_d / 2)))

    # Orbital bodies riding some orbits (separate layer so their glows blend).
    bodies = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    bd = ImageDraw.Draw(bodies, "RGBA")
    for k, (rx, ry, angle, _w, _a, color) in enumerate(orbit_specs):
        if k % 2 == 0:
            theta = rng.uniform(0, math.tau)
            ex = rx * math.cos(theta)
            ey = ry * math.sin(theta)
            ca, sa = math.cos(angle), math.sin(angle)
            bx = cx + ex * ca - ey * sa
            by = cy + ex * sa + ey * ca
            br = rng.randint(10, 20)
            body_glow = radial_glow(int(br * 6.4), GOLD, max_alpha=110, power=2.0)
            bodies.alpha_composite(body_glow, (int(bx - br * 3.2), int(by - br * 3.2)))
            bd.ellipse((bx - br, by - br, bx + br, by + br), fill=color + (255,))
            bd.ellipse(
                (bx - br * 0.55, by - br * 0.6, bx + br * 0.1, by - br * 0.05),
                fill=(255, 244, 214, 210),
            )
    img.alpha_composite(bodies)

    # Central planet (opaque) + shading/highlight on a dedicated overlay so
    # semi-transparent shading blends over the gold body instead of replacing it.
    planet_r = 92
    planet = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    pd = ImageDraw.Draw(planet, "RGBA")
    pd.ellipse((cx - planet_r, cy - planet_r, cx + planet_r, cy + planet_r), fill=GOLD + (255,))
    pd.ellipse((cx - planet_r, cy - planet_r, cx + planet_r, cy + planet_r),
               outline=(120, 78, 16, 255), width=6)
    # Soft lower-right sphere shading (radial patch, clipped to the disc below).
    shade_d = int(planet_r * 2.3)
    shade = radial_glow(shade_d, (110, 70, 14), max_alpha=140, power=1.7)
    shade_center_y = cy + planet_r * 0.62
    planet.alpha_composite(shade, (int(cx - shade_d / 2), int(shade_center_y - shade_d / 2)))
    # Warm upper-left highlight (soft radial patch, clipped to the planet disc).
    hl_d = int(planet_r * 1.7)
    hl = radial_glow(hl_d, (255, 244, 214), max_alpha=150, power=1.6)
    hl_center_x = cx - planet_r * 0.30
    hl_center_y = cy - planet_r * 0.38
    planet.alpha_composite(
        hl,
        (int(hl_center_x - hl_d / 2), int(hl_center_y - hl_d / 2)),
    )
    # Clip the whole planet overlay to the disc so glow/highlight stay inside.
    mask = Image.new("L", (s, s), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse((cx - planet_r, cy - planet_r, cx + planet_r, cy + planet_r), fill=255)
    planet.putalpha(Image.composite(planet.getchannel("A"), Image.new("L", (s, s), 0), mask))
    img.alpha_composite(planet)

    return img.convert("RGB")


def main() -> int:
    out = output_dir()
    jobs = [
        ("ripple-cyan.jpg", gen_ripple_cyan),
        ("wood-rings.jpg", gen_wood_rings),
        ("pine-grid.jpg", gen_pine_grid),
        ("violet-gold-orbit.jpg", gen_violet_gold_orbit),
    ]
    for filename, factory in jobs:
        img = factory()
        target = out / filename
        write_jpeg(img, target)
        print(f"generated {filename} {img.size[0]}x{img.size[1]} -> {target}")
    print(f"gen_puzzle_art done (seed={SEED}); next: uv run --with pillow python3 tools/build_gallery.py")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
