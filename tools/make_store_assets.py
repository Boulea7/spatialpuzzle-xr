#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""SpatialPuzzle store-material pipeline (PICO Vibe Lab / Space Program, WP8).

Composes the exact-spec marketing bitmaps for 空间拼图 SpatialPuzzle from the
REAL Compose screens rendered by the Roborazzi/Robolectric screenshot tests
(``app/src/test/kotlin/.../screenshot/GalleryScreenshotTest.kt`` and
``PuzzleDeskScreenshotTest.kt``). No headset and no adb are involved:

  store/screens/real-desk-zh.png        W1 puzzle desk (detail-1 + poster hero)
  store/screens/real-gallery-zh.png     W2 gallery & records window (detail-2)
  store/screens/real-settings-zh.png    W1 settings subwindow, 360dp (detail-3)

Regenerate the screenshots first:

  JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \\
  ANDROID_HOME=$HOME/Library/Android/sdk \\
  ./gradlew --offline :app:recordPuzzleScreens

Then build the store JPGs (Pillow; ephemeral uv env):

  uv run --with pillow python tools/make_store_assets.py

Outputs (exact pixel sizes, JPEG within the submission byte limits):

  store/poster-2560x1440.jpg   2560x1440 JPG <= 5 MiB
                               title 「把照片拼回房间」(glyph height ~11% of H)
                               + real desk frame; bottom-right kept as safe area
  store/detail-1.jpg           2560x1440 JPG <= 5 MiB  real W1 desk + feature copy (zh)
  store/detail-2.jpg           2560x1440 JPG <= 5 MiB  real W2 gallery window (zh)
  store/detail-3.jpg           2560x1440 JPG <= 5 MiB  real settings subwindow (zh,
                               top groups through reference opacity; full column is
                               store/screens/real-settings-zh.png 720x3000)
  store/detail-4.jpg           2560x1440 JPG <= 5 MiB  real W1 desk in English + EN copy

The palette follows app/src/main/kotlin/.../tokens/PuzzleTokens.kt
(暖纸白液态玻璃): Paper #F7F2E7, Board #EFE6D2, PuzzleBlue #2F6FED,
PineGreen #2E9E6B, CompleteGold #E0A93B, HintOrange #E8833A, Ink #2B2620.
All Chinese text uses the vendored SIL-OFL Noto Sans SC variable font
(tools/fonts/NotoSansSC-VF.ttf). No emoji; decorative marks are vector primitives.
"""

from __future__ import annotations

import argparse
import io
import sys
from pathlib import Path

try:
    from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont
except ImportError:  # pragma: no cover
    sys.stderr.write(
        "ERROR: Pillow is required. Run: uv run --with pillow python tools/make_store_assets.py\n"
    )
    raise SystemExit(2)

ROOT = Path(__file__).resolve().parent.parent
FONT_PATH = ROOT / "tools" / "fonts" / "NotoSansSC-VF.ttf"
SCREENS_DIR = ROOT / "store" / "screens"

W, H = 2560, 1440
MAX_BYTES = 5 * 1024 * 1024

# ---- PuzzleTokens.kt brand palette (RGB) -----------------------------------
PAPER_TOP = (247, 242, 231)     # #F7F2E7 Paper
PAPER_BOTTOM = (239, 230, 210)  # #EFE6D2 Board
INK = (43, 38, 32)              # #2B2620 Ink
INK2 = (107, 95, 78)            # #6B5F4E InkSecondary
BLUE = (47, 111, 237)           # #2F6FED PuzzleBlue
BLUE_DEEP = (32, 82, 184)       # darkened blue for white-text badges
GREEN = (46, 158, 107)          # #2E9E6B PineGreen
GOLD = (224, 169, 59)          # #E0A93B CompleteGold
ORANGE = (232, 131, 58)         # #E8833A HintOrange
WARM_SHADOW = (66, 54, 38)
WHITE = (255, 255, 255)
HAIRLINE_RGB = (94, 82, 64)

SCREEN_FILES = {
    "desk_zh": "real-desk-zh.png",
    "desk_en": "real-desk-en.png",
    "gallery_zh": "real-gallery-zh.png",
    "settings_zh": "real-settings-zh.png",
}

# The full settings evidence frame is 720x3000 (all sections). The detail-3
# composition shows the complete top groups through the reference-opacity row at
# larger scale; this crop ends in warm background after that row (ink ends ~1997px,
# the 关于 section title starts ~2046px) so no next-section fragment is visible.
SETTINGS_DETAIL_CROP_BOTTOM = 2020

APP_FOOTER_ZH = "空间拼图 SpatialPuzzle · 离线开源 PICO 空间拼图"
REPO_URL = "github.com/Boulea7/spatialpuzzle-xr"
POSTER_TITLE = "把照片拼回房间"
POSTER_BADGE = "PICO SPACE PROGRAM · 开源参赛"
POSTER_TITLE_EN = "Piece your photos back into the room"
POSTER_SUBTITLE = (
    "把自己的照片或 14 张原创手绘场景切成 3×3、4×4、5×5，"
    "在 PICO 空间面板里拖拽吸附、对位锁定；图库战绩、设置与三步引导齐备，"
    "全程离线、零运行时权限、MIT 开源。"
)
POSTER_CHIPS = ["纯离线运行", "零权限", "中英双语", "MIT 开源"]
POSTER_META = "PICO Space Pro / PICO OS 6 · 面板模式 Panel Mode"
POSTER_CAPTION = "真实对局台截图 · 拖拽吸附 / 齿边拼片 / 完成卡"


# --------------------------------------------------------------------------- #
# Fonts and text
# --------------------------------------------------------------------------- #

def font(size: int, weight: int = 700) -> ImageFont.FreeTypeFont:
    candidates = [
        FONT_PATH,
        Path("/System/Library/Fonts/PingFang.ttc"),
        Path("/System/Library/Fonts/Hiragino Sans GB.ttc"),
    ]
    for path in candidates:
        try:
            f = ImageFont.truetype(str(path), max(10, int(size)))
            try:
                f.set_variation_by_axes([weight])
            except Exception:
                try:
                    f.set_variation_by_name("Bold" if weight >= 600 else "Regular")
                except Exception:
                    pass
            return f
        except Exception:
            continue
    return ImageFont.load_default()


def text_size(draw: ImageDraw.ImageDraw, text: str, f: ImageFont.ImageFont) -> tuple[float, float]:
    box = draw.textbbox((0, 0), text, font=f)
    return box[2] - box[0], box[3] - box[1]


def draw_center(draw: ImageDraw.ImageDraw, cx: float, cy: float, text: str,
                f: ImageFont.ImageFont, fill) -> None:
    box = draw.textbbox((0, 0), text, font=f)
    w, h = box[2] - box[0], box[3] - box[1]
    draw.text((cx - w / 2 - box[0], cy - h / 2 - box[1]), text, font=f, fill=fill)


CLOSING_PUNCT = "。，；：、！？）」』】》…—"


def _is_cjk(ch: str) -> bool:
    o = ord(ch)
    return (
        0x3000 <= o <= 0x303F   # CJK symbols and punctuation
        or 0x3400 <= o <= 0x4DBF  # CJK Ext A
        or 0x4E00 <= o <= 0x9FFF  # CJK unified ideographs
        or 0xFF00 <= o <= 0xFFEF  # fullwidth forms
    )


def _wrap_tokens(text: str) -> list[str]:
    """Split text into breakable atoms: single CJK chars vs atomic Latin words
    (ASCII runs including attached punctuation/hyphens) and space separators."""
    tokens: list[str] = []
    i = 0
    while i < len(text):
        ch = text[i]
        if ch == " ":
            tokens.append(" ")
            i += 1
        elif _is_cjk(ch):
            tokens.append(ch)
            i += 1
        else:
            j = i
            while j < len(text) and text[j] != " " and not _is_cjk(text[j]):
                j += 1
            tokens.append(text[i:j])
            i = j
    return tokens


def wrap_text(draw: ImageDraw.ImageDraw, text: str, f: ImageFont.ImageFont, max_width: int) -> list[str]:
    """Greedy wrap: CJK breaks per character; Latin words stay atomic so English
    copy is never split mid-word. Closing CJK punctuation hangs on the previous
    line (no line starts with 。/，/）etc.), allowing a one-char overflow."""
    lines: list[str] = []
    for paragraph in text.split("\n"):
        current = ""
        for tok in _wrap_tokens(paragraph):
            if tok == " ":
                if not current:
                    continue  # no leading space on a new line
                if text_size(draw, current + " ", f)[0] <= max_width:
                    current += " "
                else:
                    lines.append(current.rstrip())
                    current = ""
                continue
            candidate = current + tok
            if not current or text_size(draw, candidate, f)[0] <= max_width:
                current = candidate
            elif tok in CLOSING_PUNCT:
                current = candidate  # hang the closing punctuation on this line
            else:
                lines.append(current.rstrip())
                current = tok
        lines.append(current)
    return lines


def draw_wrapped(draw: ImageDraw.ImageDraw, x: int, y: int, text: str,
                 f: ImageFont.ImageFont, fill, max_width: int, line_gap: int = 12) -> int:
    """Draw wrapped text; return the y after the last line."""
    line_h = f.size + line_gap
    for line in wrap_text(draw, text, f, max_width):
        draw.text((x, y), line, font=f, fill=fill)
        y += line_h
    return y - line_gap


# --------------------------------------------------------------------------- #
# Canvas / glass / frames
# --------------------------------------------------------------------------- #

def gradient_image(size: tuple[int, int], top: tuple[int, int, int],
                   bottom: tuple[int, int, int]) -> Image.Image:
    w, h = size
    column = Image.new("RGB", (1, h))
    px = column.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return column.resize((w, h), Image.Resampling.BILINEAR)


def add_glows(canvas: Image.Image) -> None:
    w, h = canvas.size
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    blobs = [
        ((-w * 0.14, -h * 0.28, w * 0.42, h * 0.50), BLUE, 30),
        ((w * 0.66, h * 0.55, w * 1.16, h * 1.20), GOLD, 26),
        ((w * 0.30, -h * 0.24, w * 0.92, h * 0.30), GREEN, 20),
    ]
    for box, color, alpha in blobs:
        d.ellipse(box, fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(110))
    canvas.alpha_composite(layer)


def new_canvas() -> Image.Image:
    canvas = gradient_image((W, H), PAPER_TOP, PAPER_BOTTOM).convert("RGBA")
    add_glows(canvas)
    return canvas


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return m


def composite_layer(canvas: Image.Image, painter) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    painter(ImageDraw.Draw(layer))
    canvas.alpha_composite(layer)


def paint_screen_rims(canvas: Image.Image, box: tuple[int, int, int, int], radius: int) -> None:
    x0, y0, x1, y1 = box

    def paint(d: ImageDraw.ImageDraw) -> None:
        d.rounded_rectangle(box, radius=radius, outline=(255, 255, 255, 238), width=4)
        d.rounded_rectangle((x0 + 5, y0 + 5, x1 - 5, y1 - 5),
                            radius=max(4, radius - 5), outline=(255, 255, 255, 150), width=2)

    composite_layer(canvas, paint)


def paint_hairline(canvas: Image.Image, x0: int, x1: int, y: int) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.line([(x0, y), (x1, y)], fill=HAIRLINE_RGB + (40,), width=2)
    canvas.alpha_composite(layer)


def soft_shadow(canvas: Image.Image, box: tuple[int, int, int, int], radius: int,
                dy: int = 26, blur: int = 34, alpha: int = 96) -> None:
    sh = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    x0, y0, x1, y1 = box
    sd.rounded_rectangle((x0, y0 + dy, x1, y1 + dy), radius=radius,
                         fill=WARM_SHADOW + (alpha,))
    sh = sh.filter(ImageFilter.GaussianBlur(blur))
    canvas.alpha_composite(sh)


def cover_fit(image: Image.Image, box_w: int, box_h: int) -> Image.Image:
    src_w, src_h = image.size
    scale = max(box_w / src_w, box_h / src_h)
    new_w, new_h = max(1, round(src_w * scale)), max(1, round(src_h * scale))
    resized = image.resize((new_w, new_h), Image.Resampling.LANCZOS)
    left = (new_w - box_w) // 2
    top = (new_h - box_h) // 2
    return resized.crop((left, top, left + box_w, top + box_h))


def contain_fit(image: Image.Image, box_w: int, box_h: int) -> Image.Image:
    src_w, src_h = image.size
    scale = min(box_w / src_w, box_h / src_h)
    new_w, new_h = max(1, round(src_w * scale)), max(1, round(src_h * scale))
    return image.resize((new_w, new_h), Image.Resampling.LANCZOS)


def paste_frame_cover(canvas: Image.Image, shot: Image.Image,
                      box: tuple[int, int, int, int], radius: int) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    soft_shadow(canvas, box, radius)
    fitted = cover_fit(shot.convert("RGBA"), w, h)
    canvas.paste(fitted, (x0, y0), rounded_mask((w, h), radius))
    paint_screen_rims(canvas, box, radius)


def paste_frame_contain(canvas: Image.Image, shot: Image.Image,
                         area: tuple[int, int, int, int], radius: int) -> tuple[int, int, int, int]:
    """Fit the whole screenshot inside ``area`` (no crop); return the real box."""
    ax0, ay0, ax1, ay1 = area
    aw, ah = ax1 - ax0, ay1 - ay0
    fitted = contain_fit(shot.convert("RGBA"), aw, ah)
    fw, fh = fitted.size
    x0 = ax0 + (aw - fw) // 2
    y0 = ay0 + (ah - fh) // 2
    box = (x0, y0, x0 + fw, y0 + fh)
    soft_shadow(canvas, box, radius, dy=22, blur=30, alpha=92)
    canvas.paste(fitted, (x0, y0), rounded_mask((fw, fh), radius))
    paint_screen_rims(canvas, box, radius)
    return box


def pill(draw: ImageDraw.ImageDraw, box: tuple[int, int, int, int], fill,
         outline=None, width: int = 2, radius: int | None = None) -> None:
    r = radius if radius is not None else (box[3] - box[1]) // 2
    draw.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


def gradient_pill(canvas: Image.Image, box: tuple[int, int, int, int], radius: int,
                  top: tuple[int, int, int], bottom: tuple[int, int, int]) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    soft_shadow(canvas, box, radius, dy=10, blur=18, alpha=70)
    grad = gradient_image((w, h), top, bottom).convert("RGBA")
    canvas.paste(grad, (x0, y0), rounded_mask((w, h), radius))
    composite_layer(canvas, lambda d: d.rounded_rectangle(
        box, radius=radius, outline=(255, 255, 255, 120), width=3))


def decorative_rings(canvas: Image.Image, cx: float, cy: float,
                     rings: tuple[tuple[int, int, int, int], ...] = (
                         (560, 26, 6, 60), (470, 34, 4, 46), (380, 22, 3, 34))) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    rd = ImageDraw.Draw(layer)
    for r, alpha, width, _a in rings:
        rd.ellipse((cx - r, cy - r, cx + r, cy + r), outline=BLUE + (alpha,), width=width)
    canvas.alpha_composite(layer)


# --------------------------------------------------------------------------- #
# Shared detail chrome
# --------------------------------------------------------------------------- #

def detail_header(canvas: Image.Image, idx: int, zh: str, en: str) -> None:
    badge = (110, 88, 206, 184)
    gradient_pill(canvas, badge, 26, BLUE, BLUE_DEEP)
    d = ImageDraw.Draw(canvas)
    draw_center(d, 158, 138, f"{idx:02d}", font(46, 700), WHITE)
    d.text((238, 92), zh, font=font(76, 700), fill=INK)
    d.text((242, 190), en, font=font(36, 600), fill=BLUE_DEEP)
    paint_hairline(canvas, 110, 2450, 286)


def detail_footer(canvas: Image.Image) -> None:
    d = ImageDraw.Draw(canvas)
    f = font(28, 500)
    d.text((110, 1362), APP_FOOTER_ZH, font=f, fill=INK2)
    rw, _ = text_size(d, REPO_URL, f)
    d.text((2450 - rw, 1362), REPO_URL, font=f, fill=INK2)


def feature_card(canvas: Image.Image, box: tuple[int, int, int, int], accent: tuple[int, int, int],
                 index: int, title: str, body: str, title_size: int = 34,
                 body_size: int = 26, body_width: int | None = None) -> None:
    """Glass feature card with an accent number tile, title and wrapped body."""
    x0, y0, x1, y1 = box
    soft_shadow(canvas, box, 24, dy=14, blur=22, alpha=60)
    card = gradient_image((x1 - x0, y1 - y0), (255, 255, 255), (250, 247, 240)).convert("RGBA")
    canvas.paste(card, (x0, y0), rounded_mask((x1 - x0, y1 - y0), 24))
    composite_layer(canvas, lambda d: d.rounded_rectangle(
        box, radius=24, outline=HAIRLINE_RGB + (34,), width=2))

    d = ImageDraw.Draw(canvas)
    tile = (x0 + 22, y0 + 22, x0 + 82, y0 + 82)
    gradient_pill(canvas, tile, 18, accent, tuple(max(0, c - 40) for c in accent))
    draw_center(d, (tile[0] + tile[2]) / 2, (tile[1] + tile[3]) / 2 + 1,
               str(index), font(34, 700), WHITE)

    tx = x0 + 104
    d.text((tx, y0 + 20), title, font=font(title_size, 700), fill=INK)
    bw = body_width if body_width is not None else (x1 - tx - 28)
    draw_wrapped(d, tx, y0 + 72, body, font(body_size, 400), INK2, bw, line_gap=10)


# --------------------------------------------------------------------------- #
# Poster
# --------------------------------------------------------------------------- #

def render_poster(desk_shot: Image.Image) -> Image.Image:
    canvas = new_canvas()
    d = ImageDraw.Draw(canvas)
    lx = 140

    # Contest badge.
    bf = font(30, 600)
    bw, bh = text_size(d, POSTER_BADGE, bf)
    badge_box = (lx, 108, lx + int(bw + 64), 180)
    gradient_pill(canvas, badge_box, 36, BLUE, BLUE_DEEP)
    draw_center(d, (badge_box[0] + badge_box[2]) / 2, 145, POSTER_BADGE, bf, WHITE)

    # Hero title — 158px glyphs (~11% of the 1440px height, well above the 6% bar).
    # Place the accent underline from the measured ink bottom so the strokes sit
    # clearly BELOW the glyphs with clearance (never crossing the title shapes).
    title_font = font(158, 700)
    title_x, title_y = lx - 6, 214
    title_box = d.textbbox((title_x, title_y), POSTER_TITLE, font=title_font)
    d.text((title_x, title_y), POSTER_TITLE, font=title_font, fill=INK)
    bar_y = title_box[3] + 26
    # Brand accent bars under the title (blue + gold), below the ink edge.
    pill(d, (lx + 4, bar_y, lx + 360, bar_y + 14), fill=BLUE, radius=7)
    pill(d, (lx + 372, bar_y, lx + 470, bar_y + 14), fill=GOLD, radius=7)

    en_y = bar_y + 42
    d.text((lx, en_y), POSTER_TITLE_EN, font=font(54, 700), fill=BLUE_DEEP)
    draw_wrapped(d, lx, en_y + 88, POSTER_SUBTITLE, font(38, 400), INK2,
                 max_width=1080, line_gap=14)

    # Feature chips.
    cf = font(30, 600)
    cx, cy = lx, 838
    ch_h = 66
    for chip in POSTER_CHIPS:
        cw, _ = text_size(d, chip, cf)
        cw += 56
        if cx + cw > 1240:
            cx = lx
            cy += 88
        pill(d, (cx, cy, cx + cw, cy + ch_h), fill=(255, 255, 255, 236),
             outline=HAIRLINE_RGB + (60,), width=2, radius=ch_h // 2)
        draw_center(d, cx + cw / 2, cy + ch_h / 2 + 1, chip, cf, INK)
        cx += cw + 22

    d.text((lx, 1218), POSTER_META, font=font(30, 500), fill=INK2)
    d.text((lx, 1356), APP_FOOTER_ZH, font=font(26, 500), fill=INK2)
    rw, _ = text_size(d, REPO_URL, font(26, 500))
    d.text((2450 - rw, 1356), REPO_URL, font=font(26, 500), fill=INK2)

    # Right: decorative rings + the real W1 desk frame (aspect-matched cover).
    decorative_rings(canvas, 1860, 640)
    frame_box = (1300, 250, 2420, 1010)  # 1120x760 ~= desk 2560x1720 (1.488)
    paste_frame_cover(canvas, desk_shot, frame_box, radius=44)

    cap_f = font(32, 600)
    cw, _ = text_size(d, POSTER_CAPTION, cap_f)
    cap_w = int(cw + 64)
    cap_box = (frame_box[0], 1046, frame_box[0] + cap_w, 1118)
    # White-glass / blue caption pill: no near-black fill or border anywhere in
    # the store art; the pill uses the same glass gradient + blue hairline as
    # the feature chrome and deep-blue text.
    gradient_pill(canvas, cap_box, 36, WHITE, (232, 240, 255))
    composite_layer(canvas, lambda dd: dd.rounded_rectangle(
        cap_box, radius=36, outline=BLUE + (150,), width=2))
    draw_center(d, (cap_box[0] + cap_box[2]) / 2, 1083, POSTER_CAPTION, cap_f, BLUE_DEEP)

    # Bottom-right quadrant (x>1500, y>1180) is intentionally left as the
    # platform safe area; no text or frame lands there.
    return canvas.convert("RGB")


# --------------------------------------------------------------------------- #
# Detail 1 — W1 desk
# --------------------------------------------------------------------------- #

def render_detail_1(desk_shot: Image.Image) -> Image.Image:
    canvas = new_canvas()
    detail_header(canvas, 1, "真实对局台", "Puzzle desk — drag, snap, lock")

    cards = [
        (BLUE, "拖拽与吸附",
         "触摸越过 slop 才抓起碎片；靠近格位自动吸附，手柄射线、凝视与键盘方向键等价操作。"),
        (GREEN, "对位才锁定",
         "正确格以松绿粗描边 + 对勾角标提示；锁定有 180ms 弹簧与金色脉冲，减少动效时静态呈现。"),
        (ORANGE, "齿边与提示",
         "Jigsaw 齿形经 Path 裁剪，或方片圆角；参考图四档透明度，橙色提示标记 3 秒有限消失。"),
        (GOLD, "完成与保存",
         "完成卡整图淡入 + 金边，统计用时 / 步数 / 提示与新纪录徽章，可保存完成图到系统相册。"),
    ]
    card_x0, card_x1 = 110, 752
    card_h, gap = 208, 24
    y = 340
    for i, (accent, title, body) in enumerate(cards, start=1):
        feature_card(
            canvas, (card_x0, y, card_x1, y + card_h), accent, i, title, body,
            title_size=34, body_size=26,
        )
        y += card_h + gap

    # Right: the full desk frame matched to its 1.488 aspect inside the area.
    paste_frame_contain(canvas, desk_shot, (800, 340, 2450, 1300), radius=40)
    detail_footer(canvas)
    return canvas.convert("RGB")


# --------------------------------------------------------------------------- #
# Detail 2 — W2 gallery & records (portrait window)
# --------------------------------------------------------------------------- #

def render_detail_2(gallery_shot: Image.Image) -> Image.Image:
    canvas = new_canvas()
    detail_header(canvas, 2, "图库与战绩", "Gallery & records — 14 pictures, best marks, imports")

    cards = [
        (BLUE, "14 张原创场景图库",
         "14 张 Pillow 手绘场景（日落群山、夜城、灯塔、狐狸、太空、曼陀罗、锦鲤、气球、雪屋、猫、机器人等）随 APK 分发；卡片标题随中 / 英语言即时切换。"),
        (GREEN, "每图三难度最佳",
         "3×3 / 4×4 / 5×5 分别记录最佳用时与最少步数，卡片直接显示如「4×4 04:12 · 21 步」。"),
        (ORANGE, "我的照片四入口",
         "相册 Photo Picker、SAF 文件、系统分享、GazeDrop 收件箱；导入副本只存应用私有目录，可删除。"),
        (GOLD, "战绩页与错误恢复",
         "每图每难度最佳、累计完成数与最近 20 局；导入失败显示不可读 / 选择器不可用 / 空收件箱横幅并可重试。"),
    ]
    card_x0, card_x1 = 110, 1660
    card_h, gap = 200, 24
    y = 340
    for i, (accent, title, body) in enumerate(cards, start=1):
        feature_card(
            canvas, (card_x0, y, card_x1, y + card_h), accent, i, title, body,
            title_size=36, body_size=28,
        )
        y += card_h + gap

    # Right: the 760x880dp portrait gallery window (shot aspect 0.864).
    paste_frame_contain(canvas, gallery_shot, (1720, 320, 2450, 1310), radius=36)
    detail_footer(canvas)
    return canvas.convert("RGB")


# --------------------------------------------------------------------------- #
# Detail 3 — settings subwindow (narrow 360dp)
# --------------------------------------------------------------------------- #

def render_detail_3(settings_shot: Image.Image) -> Image.Image:
    canvas = new_canvas()
    detail_header(canvas, 3, "设置与无障碍", "Settings subwindow — language, theme, scale, feedback, legal")

    # Use the clean top band of the full 720x3000 settings capture so every row
    # shown in the marketing frame is complete (no half-cut segmented control).
    shot = settings_shot
    if shot.height > SETTINGS_DETAIL_CROP_BOTTOM:
        shot = shot.crop((0, 0, shot.width, SETTINGS_DETAIL_CROP_BOTTOM))

    rows = [
        (BLUE, "语言即时切换", "中文 / English 下一帧生效，不重建 Activity"),
        (GREEN, "三套主题", "浅色液态玻璃、深色、实底高对比"),
        (GOLD, "三档文字大小", "1.0 / 1.15 / 1.3 接入 fontScale"),
        (ORANGE, "动效与反馈", "减少动效、提示音 + 音量滑块、触觉开关"),
        (BLUE, "拼图偏好", "经典齿边 / 方片；参考图四档不透明度"),
        (GREEN, "法律与台账", "隐私政策、MIT、素材台账、第三方声明内置滚动阅读"),
        ((176, 69, 47), "清除全部数据", "二次确认后删除存档 / 战绩 / 导入图，设置保留"),
    ]
    x0, x1 = 110, 1830
    row_h, gap = 118, 12
    y = 336
    d = ImageDraw.Draw(canvas)
    for i, (accent, title, body) in enumerate(rows, start=1):
        box = (x0, y, x1, y + row_h)
        soft_shadow(canvas, box, 22, dy=12, blur=20, alpha=56)
        card = gradient_image((x1 - x0, row_h), (255, 255, 255), (250, 247, 240)).convert("RGBA")
        canvas.paste(card, (x0, y), rounded_mask((x1 - x0, row_h), 22))
        composite_layer(canvas, lambda dd, b=box: dd.rounded_rectangle(
            b, radius=22, outline=HAIRLINE_RGB + (34,), width=2))
        # Accent index tile.
        tile = (x0 + 20, y + 29, x0 + 78, y + 87)
        gradient_pill(canvas, tile, 16, accent, tuple(max(0, c - 40) for c in accent))
        draw_center(d, (tile[0] + tile[2]) / 2, (tile[1] + tile[3]) / 2 + 1,
                    str(i), font(30, 700), WHITE)
        d.text((x0 + 100, y + 20), title, font=font(32, 700), fill=INK)
        d.text((x0 + 100, y + 66), body, font=font(25, 400), fill=INK2)
        y += row_h + gap

    # Right: the narrow 360dp settings column; the cropped top band is
    # 720x2060 (aspect ~0.35), fitted whole inside the right area.
    paste_frame_contain(canvas, shot, (1900, 300, 2460, 1320), radius=32)
    detail_footer(canvas)
    return canvas.convert("RGB")


# --------------------------------------------------------------------------- #
# Detail 4 — W1 desk in English (bilingual / input parity evidence)
# --------------------------------------------------------------------------- #

def render_detail_4(desk_en_shot: Image.Image) -> Image.Image:
    canvas = new_canvas()
    detail_header(canvas, 4, "Puzzle desk", "真实对局台 · drag, snap, lock — gaze, pinch, controller, keyboard")

    cards = [
        (BLUE, "Drag & snap",
         "Grab a piece after the touch slop; it snaps to the nearest cell at 0.42 grid. "
         "Controller ray, gaze-pinch and arrow keys are equivalent."),
        (GREEN, "Lock only on match",
         "A correct cell gets a pine-green outline and check badge; locking plays a 180ms "
         "spring and gold pulse (static with reduce motion)."),
        (ORANGE, "Jigsaw edges & hints",
         "Jigsaw tabs are clipped with Path geometry, or use square tiles; the reference "
         "image has four opacity steps and hints fade after 3 seconds."),
        (GOLD, "Finish & save",
         "The completion card fades in with a gold rim, time/moves/hints and new-record "
         "badges; save the finished picture to the system gallery."),
    ]
    card_x0, card_x1 = 110, 752
    card_h, gap = 208, 24
    y = 340
    for i, (accent, title, body) in enumerate(cards, start=1):
        feature_card(
            canvas, (card_x0, y, card_x1, y + card_h), accent, i, title, body,
            title_size=34, body_size=24,
        )
        y += card_h + gap

    # Right: the full English W1 desk frame (same 1.488 aspect as the zh frame).
    paste_frame_contain(canvas, desk_en_shot, (800, 340, 2450, 1300), radius=40)
    detail_footer(canvas)
    return canvas.convert("RGB")


# --------------------------------------------------------------------------- #
# JPEG output / entry point
# --------------------------------------------------------------------------- #

def save_jpg_limited(image: Image.Image, path: Path, max_bytes: int) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    rgb = image.convert("RGB")
    quality = 92
    while quality >= 55:
        buf = io.BytesIO()
        rgb.save(buf, format="JPEG", quality=quality, optimize=True, progressive=False)
        data = buf.getvalue()
        if len(data) <= max_bytes or quality == 55:
            path.write_bytes(data)
            return len(data)
        quality -= 4
    raise RuntimeError(f"could not compress {path.name} under {max_bytes} bytes")


def load_shot(path: Path, role: str) -> Image.Image:
    if not path.exists():
        sys.stderr.write(
            f"ERROR: {role} screenshot not found: {path}\n"
            "       Generate the real Compose screens first:\n"
            "       JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 "
            "ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew --offline :app:recordPuzzleScreens\n"
        )
        raise SystemExit(2)
    img = Image.open(path)
    print(f"[..] {role:14s} {path.name} ({img.size[0]}x{img.size[1]})")
    return img


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate SpatialPuzzle store JPG materials from real Compose screenshots.")
    parser.add_argument("--root", type=Path, default=ROOT)
    parser.add_argument("--out-dir", type=Path, default=None)
    parser.add_argument("--screens-dir", type=Path, default=None)
    args = parser.parse_args(argv)
    root = args.root.resolve()
    out_dir = (args.out_dir or (root / "store")).resolve()
    screens_dir = (args.screens_dir or (root / "store" / "screens")).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)

    if not FONT_PATH.is_file():
        print(f"ERROR: bundled font missing: {FONT_PATH}", file=sys.stderr)
        return 2

    shots = {key: load_shot(screens_dir / filename, key)
             for key, filename in SCREEN_FILES.items()}

    jobs: list[tuple[str, Image.Image]] = [
        ("poster-2560x1440.jpg", render_poster(shots["desk_zh"])),
        ("detail-1.jpg", render_detail_1(shots["desk_zh"])),
        ("detail-2.jpg", render_detail_2(shots["gallery_zh"])),
        ("detail-3.jpg", render_detail_3(shots["settings_zh"])),
        ("detail-4.jpg", render_detail_4(shots["desk_en"])),
    ]

    ok = True
    for name, image in jobs:
        path = out_dir / name
        nbytes = save_jpg_limited(image, path, MAX_BYTES)
        with Image.open(path) as check:
            size_ok = check.size == (W, H)
            fmt_ok = check.format == "JPEG"
        bytes_ok = nbytes <= MAX_BYTES
        good = size_ok and fmt_ok and bytes_ok
        ok = ok and good
        print(f"[{'ok' if good else 'FAIL'}] store/{name} {W}x{H} JPEG "
              f"{nbytes // 1024} KiB (limit {MAX_BYTES // (1024 * 1024)} MiB)")
    print("Store asset pipeline complete: poster + 4 detail frames use the real WP8 Compose renders."
          if ok else "ERROR: one or more assets failed verification.")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
