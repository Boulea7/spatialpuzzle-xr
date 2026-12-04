#!/usr/bin/env python3
"""SpatialPuzzle 原创品牌物料生成器（WP1）。

从固定品牌色板与原创几何（暖纸底 #F7F2E7 + 拼图蓝 #2F6FED 齿片 +
松绿 #2E9E6B 对位角标 + 完成金 #E0A93B）一次性生成：

  app/src/main/res/drawable/icon_3d_layer_{0,1,2}.png   PXRC-R1001 三层图标
  app/src/main/res/drawable/icon_3d_sdf_{0,1,2}.png      SDF 深度掩码
  app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png  启动器图标
  store/icon-1024.jpg                                    Vibe Lab 图标 1024
  store/square-poster-1024.jpg                           方海报 1024
  store/poster-2560x1440.jpg                             宽海报 2560x1440（标题「把照片拼回房间」）
  store/detail-1.jpg                                     2560x1440 原创品牌帧（WP8 换真实截图合成）

所有图形为本项目原创 Canvas/Pillow 几何，不含任何第三方游戏/影视 IP 形象或素材；
字体使用 tools/fonts/NotoSansSC-VF.ttf（SIL OFL 1.1，随仓附带 OFL 文本）。

产物入库后 Android 构建不依赖 Pillow；仅在需要重生成品牌物料时运行：

    uv run --with pillow python tools/make_icon.py

（或 `python3 -m venv .venv && .venv/bin/pip install pillow && .venv/bin/python tools/make_icon.py`。）
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

REPO_ROOT = Path(__file__).resolve().parent.parent
RES_DRAWABLE = REPO_ROOT / "app" / "src" / "main" / "res" / "drawable"
RES_MIPMAP = REPO_ROOT / "app" / "src" / "main" / "res" / "mipmap-xxxhdpi"
STORE = REPO_ROOT / "store"
FONT_PATH = REPO_ROOT / "tools" / "fonts" / "NotoSansSC-VF.ttf"

SIZE = 1024
WIDE_W, WIDE_H = 2560, 1440

PAPER = (0xF7, 0xF2, 0xE7)
PAPER_LIGHT = (0xFB, 0xF7, 0xEC)
BOARD = (0xEF, 0xE6, 0xD2)
BLUE = (0x2F, 0x6F, 0xED)
GREEN = (0x2E, 0x9E, 0x6B)
GOLD = (0xE0, 0xA9, 0x3B)
INK = (0x2B, 0x26, 0x20)
INK_SECONDARY = (0x6B, 0x5F, 0x4E)
SHADOW_BROWN = (0x2B, 0x26, 0x20)


def font(size: int, weight: int = 700) -> ImageFont.FreeTypeFont:
    """加载随仓 Noto Sans SC 可变字体并尝试设置字重；失败回退默认实例。"""
    f = ImageFont.truetype(str(FONT_PATH), size)
    try:
        f.set_variation_by_axes([weight])
    except Exception:
        try:
            f.set_variation_by_name("Bold" if weight >= 600 else "Regular")
        except Exception:
            pass
    return f


def new_canvas(size: int = SIZE) -> Image.Image:
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def paper_background(size: int = SIZE) -> Image.Image:
    """不透明暖纸底 + 左上柔光 + 右下暖边（全部像素 alpha=255，满足 R1001 layer0）。"""
    img = Image.new("RGBA", (size, size), PAPER + (255,))
    # 左上柔光：大块浅色椭圆模糊。
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    d.ellipse((-size * 0.25, -size * 0.30, size * 0.95, size * 0.90), fill=PAPER_LIGHT + (110,))
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.08))
    img = Image.alpha_composite(img, glow)
    # 右下暖边。
    warm = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(warm)
    d.ellipse((size * 0.35, size * 0.45, size * 1.35, size * 1.30), fill=BOARD + (90,))
    warm = warm.filter(ImageFilter.GaussianBlur(size * 0.10))
    img = Image.alpha_composite(img, warm)
    return img


def _piece_silhouette(size: int) -> Image.Image:
    """蓝色齿片剪影（2x 超采样后缩回，边缘平滑）；含顶部齿钮与右侧齿槽。"""
    ss = 2
    s = size * ss
    layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    u = s
    body_left, body_top = u * 0.12, u * 0.26
    body_w, body_h = u * 0.62, u * 0.58
    radius = u * 0.11
    # 主体。
    d.rounded_rectangle(
        (body_left, body_top, body_left + body_w, body_top + body_h),
        radius=radius, fill=BLUE + (255,),
    )
    # 顶部齿钮（tab）。
    tab_cx = body_left + body_w * 0.42
    tab_r = u * 0.135
    d.ellipse((tab_cx - tab_r, body_top - tab_r, tab_cx + tab_r, body_top + tab_r), fill=BLUE + (255,))
    # 右侧齿槽（blank）：用透明圆咬出凹口。
    socket_cx = body_left + body_w
    socket_cy = body_top + body_h * 0.52
    socket_r = u * 0.115
    d.ellipse(
        (socket_cx - socket_r, socket_cy - socket_r, socket_cx + socket_r, socket_cy + socket_r),
        fill=(0, 0, 0, 0),
    )
    return layer.resize((size, size), Image.LANCZOS)


def piece_layer(size: int = SIZE) -> Image.Image:
    """layer_1：带暖棕软投影与左上高光的拼图蓝齿片（透明背景）。"""
    out = new_canvas(size)
    sil = _piece_silhouette(size)
    # 暖棕软投影：剪影 alpha 压到 ~22%、模糊后轻微下移（语义对齐
    # PuzzleTokens.PieceShadow #00000022；绝不用不透明黑边）。
    shadow_mask = sil.getchannel("A").point(lambda a: int(a * 0.22))
    shadow = Image.new("RGBA", (size, size), SHADOW_BROWN + (255,))
    shadow.putalpha(shadow_mask)
    shadow = shadow.filter(ImageFilter.GaussianBlur(size * 0.010))
    shifted = new_canvas(size)
    shifted.paste(shadow, (0, int(size * 0.018)), shadow)
    out = Image.alpha_composite(out, shifted)
    out = Image.alpha_composite(out, sil)
    # 左上高光。
    hl = new_canvas(size)
    d = ImageDraw.Draw(hl)
    d.rounded_rectangle(
        (size * 0.18, size * 0.31, size * 0.73, size * 0.41),
        radius=size * 0.05, fill=(255, 255, 255, 46),
    )
    hl = hl.filter(ImageFilter.GaussianBlur(size * 0.006))
    out = Image.alpha_composite(out, hl)
    return out


def badge_layer(size: int = SIZE) -> Image.Image:
    """layer_2：松绿对位角标 + 暖纸对勾 + 完成金小点（透明背景）。"""
    out = new_canvas(size)
    d = ImageDraw.Draw(out)
    u = size
    # 松绿角标。
    badge = u * 0.30
    bx, by = u * 0.66, u * 0.05
    d.rounded_rectangle((bx, by, bx + badge, by + badge), radius=u * 0.08, fill=GREEN + (255,))
    # 对勾。
    lw = max(6, int(u * 0.055))
    d.line(
        [
            (bx + badge * 0.20, by + badge * 0.52),
            (bx + badge * 0.42, by + badge * 0.72),
            (bx + badge * 0.82, by + badge * 0.28),
        ],
        fill=PAPER + (255,), width=lw, joint="curve",
    )
    # 完成金小点。
    gr = u * 0.075
    gx, gy = u * 0.17, u * 0.88
    d.ellipse((gx - gr, gy - gr, gx + gr, gy + gr), fill=GOLD + (255,))
    # 金点柔光。
    glow = new_canvas(size)
    gd = ImageDraw.Draw(glow)
    gd.ellipse((gx - gr * 1.8, gy - gr * 1.8, gx + gr * 1.8, gy + gr * 1.8), fill=GOLD + (60,))
    glow = glow.filter(ImageFilter.GaussianBlur(u * 0.02))
    return Image.alpha_composite(glow, out)


def mark_transparent(size: int = SIZE) -> Image.Image:
    """完整品牌标记（齿片 + 角标），透明底，用于海报合成。"""
    return Image.alpha_composite(piece_layer(size), badge_layer(size))


def sdf_mask(shape: str, size: int = SIZE) -> Image.Image:
    """生成 SDF 风格的白色轮廓掩码（黑底、柔边），RGB PNG。"""
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    u = size
    if shape == "background":
        d.rounded_rectangle((0, 0, u, u), radius=u * 0.18, fill=255)
    elif shape == "piece":
        sil = _piece_silhouette(size).getchannel("A")
        mask = sil
    elif shape == "badge":
        layer = badge_layer(size).getchannel("A")
        mask = layer
    mask = mask.filter(ImageFilter.GaussianBlur(u * 0.006))
    return mask.convert("RGB")


def save_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG")
    print(f"PNG  {path.relative_to(REPO_ROOT)}  {img.size[0]}x{img.size[1]}  {path.stat().st_size}B")


def save_jpg(img: Image.Image, path: Path, quality: int = 92) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(path, "JPEG", quality=quality, optimize=True)
    print(f"JPG  {path.relative_to(REPO_ROOT)}  {img.size[0]}x{img.size[1]}  {path.stat().st_size}B")


def draw_board_motif(draw_img: Image.Image, box: tuple[float, float, float, float]) -> None:
    """在给定矩形内绘制 3×3 棋盘品牌帧（与 Compose PuzzleBoardPreview 同源）。"""
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    board = min(w, h)
    left = x0 + (w - board) / 2
    top = y0 + (h - board) / 2
    cell = board / 3
    layer = Image.new("RGBA", draw_img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    # 投影。
    d.rounded_rectangle((left + 6, top + 10, left + board + 6, top + board + 10),
                        radius=board * 0.04, fill=SHADOW_BROWN + (45,))
    layer = layer.filter(ImageFilter.GaussianBlur(6))
    draw_img.alpha_composite(layer)
    d = ImageDraw.Draw(draw_img)
    d.rounded_rectangle((left, top, left + board, top + board),
                        radius=board * 0.04, fill=BOARD + (255,))
    grid = INK + (46,)
    for i in (1, 2):
        p = i * cell
        d.line((left + p, top, left + p, top + board), fill=grid, width=3)
        d.line((left, top + p, left + board, top + p), fill=grid, width=3)

    def piece(c: int, r: int, color: tuple[int, int, int], tab: str) -> None:
        # 片体在格内留 14% 边距，齿钮半径小于边距，保证齿形不越出棋盘。
        m = cell * 0.14
        ps = cell - 2 * m
        px = left + c * cell + m
        py = top + r * cell + m
        d.rounded_rectangle((px, py, px + ps, py + ps), radius=ps * 0.14, fill=color + (255,))
        tr = ps * 0.17
        if tab == "top":
            cx, cy = px + ps * 0.42, py
        else:
            cx, cy = px + ps * 0.58, py + ps
        d.ellipse((cx - tr, cy - tr, cx + tr, cy + tr), fill=color + (255,))
        d.rounded_rectangle((px + ps * 0.10, py + ps * 0.08, px + ps * 0.60, py + ps * 0.18),
                            radius=ps * 0.05, fill=(255, 255, 255, 46))

    piece(0, 0, BLUE, "top")
    piece(2, 2, BLUE, "bottom")
    # 锁定的中心松绿片 + 金描边 + 对勾（与格内边距一致）。
    m = cell * 0.14
    ls = cell - 2 * m
    lx, ly = left + cell + m, top + cell + m
    d.rounded_rectangle((lx - 4, ly - 4, lx + ls + 4, ly + ls + 4),
                        radius=cell * 0.12, outline=GOLD + (255,), width=6)
    d.rounded_rectangle((lx, ly, lx + ls, ly + ls), radius=cell * 0.10, fill=GREEN + (255,))
    d.line([
        (lx + ls * 0.24, ly + ls * 0.52),
        (lx + ls * 0.44, ly + ls * 0.72),
        (lx + ls * 0.78, ly + ls * 0.30),
    ], fill=PAPER + (255,), width=int(cell * 0.09), joint="curve")
    d.ellipse((left + cell * 2.72 - cell * 0.07, top + cell * 0.28 - cell * 0.07,
               left + cell * 2.72 + cell * 0.07, top + cell * 0.28 + cell * 0.07), fill=GOLD + (255,))


def build_wide_poster() -> Image.Image:
    img = Image.new("RGBA", (WIDE_W, WIDE_H), PAPER + (255,))
    glow = Image.new("RGBA", (WIDE_W, WIDE_H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-WIDE_W * 0.15, -WIDE_H * 0.4, WIDE_W * 0.75, WIDE_H * 1.1), fill=PAPER_LIGHT + (120,))
    glow = glow.filter(ImageFilter.GaussianBlur(120))
    img = Image.alpha_composite(img, glow)

    d = ImageDraw.Draw(img)
    # 左侧文案。
    title_font = font(168, 700)
    d.text((180, 470), "把照片拼回房间", font=title_font, fill=INK + (255,))
    # 蓝色强调条 + 松绿小方。
    d.rounded_rectangle((186, 690, 560, 716), radius=13, fill=BLUE + (255,))
    d.rounded_rectangle((586, 690, 612, 716), radius=8, fill=GREEN + (255,))
    sub_font = font(58, 600)
    d.text((180, 760), "空间拼图 · SpatialPuzzle", font=sub_font, fill=BLUE + (255,))
    body_font = font(42, 400)
    d.text((180, 850), "开源离线的 PICO 空间拼图 · 中英双语 · 双窗口", font=body_font, fill=INK_SECONDARY + (255,))

    # 右侧品牌大标记。
    mark = mark_transparent(980)
    img.alpha_composite(mark, (WIDE_W - 1080, (WIDE_H - 980) // 2 - 10))
    return img


def build_square_poster() -> Image.Image:
    img = paper_background(SIZE)
    mark = mark_transparent(640)
    img.alpha_composite(mark, ((SIZE - 640) // 2, 120))
    d = ImageDraw.Draw(img)
    title_font = font(104, 700)
    d.text((SIZE // 2, 838), "空间拼图", font=title_font, fill=INK + (255,), anchor="mm")
    tag_font = font(44, 500)
    d.text((SIZE // 2, 930), "把照片拼回房间", font=tag_font, fill=INK_SECONDARY + (255,), anchor="mm")
    return img


def build_detail_frame() -> Image.Image:
    """detail-1：2560×1440 原创品牌帧（棋盘 motif + 标题；WP8 换真实截图合成）。"""
    img = Image.new("RGBA", (WIDE_W, WIDE_H), PAPER + (255,))
    glow = Image.new("RGBA", (WIDE_W, WIDE_H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-200, -300, 1800, 1500), fill=PAPER_LIGHT + (120,))
    glow = glow.filter(ImageFilter.GaussianBlur(120))
    img = Image.alpha_composite(img, glow)

    # 左侧大棋盘品牌帧。
    board_layer = Image.new("RGBA", (WIDE_W, WIDE_H), (0, 0, 0, 0))
    draw_board_motif(board_layer, (120, 180, 1420, 1260))
    img = Image.alpha_composite(img, board_layer)

    d = ImageDraw.Draw(img)
    d.text((1560, 430), "空间拼图", font=font(150, 700), fill=INK + (255,))
    d.rounded_rectangle((1568, 610, 1900, 636), radius=13, fill=BLUE + (255,))
    d.text((1560, 700), "把照片拼回房间", font=font(86, 700), fill=INK + (255,))
    for i, (txt, color) in enumerate([
        ("3×3 / 4×4 / 5×5 网格", BLUE),
        ("吸附对位 · 绝不自动合并", GREEN),
        ("图库 + 战绩双窗口", GOLD),
    ]):
        y = 880 + i * 110
        d.rounded_rectangle((1560, y, 1600, y + 40), radius=10, fill=color + (255,))
        d.text((1628, y + 20), txt, font=font(44, 500), fill=INK + (255,), anchor="lm")
    return img


def main() -> None:
    RES_DRAWABLE.mkdir(parents=True, exist_ok=True)
    RES_MIPMAP.mkdir(parents=True, exist_ok=True)
    STORE.mkdir(parents=True, exist_ok=True)

    bg = paper_background(SIZE)
    piece = piece_layer(SIZE)
    badge = badge_layer(SIZE)

    save_png(bg, RES_DRAWABLE / "icon_3d_layer_0.png")
    save_png(piece, RES_DRAWABLE / "icon_3d_layer_1.png")
    save_png(badge, RES_DRAWABLE / "icon_3d_layer_2.png")

    save_png(sdf_mask("background"), RES_DRAWABLE / "icon_3d_sdf_0.png")
    save_png(sdf_mask("piece"), RES_DRAWABLE / "icon_3d_sdf_1.png")
    save_png(sdf_mask("badge"), RES_DRAWABLE / "icon_3d_sdf_2.png")

    launcher = Image.alpha_composite(Image.alpha_composite(bg, piece), badge)
    save_png(launcher, RES_MIPMAP / "ic_spatial_launcher.png")
    save_jpg(launcher, STORE / "icon-1024.jpg", quality=93)

    save_jpg(build_square_poster(), STORE / "square-poster-1024.jpg", quality=92)
    save_jpg(build_wide_poster(), STORE / "poster-2560x1440.jpg", quality=90)
    save_jpg(build_detail_frame(), STORE / "detail-1.jpg", quality=90)

    print("SpatialPuzzle brand assets generated.")


if __name__ == "__main__":
    main()
