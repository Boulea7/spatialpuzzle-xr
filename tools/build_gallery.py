#!/usr/bin/env python3
"""Build and verify the SpatialPuzzle bundled gallery (WP5, SPEC section 3.3).

Pipeline (build mode, requires Pillow)
--------------------------------------
1. The 14 distinctive original scene illustrations are drawn by
   ``tools/gen_puzzle_art.py`` (committed Pillow primitives, fixed per-scene
   seeds, MIT) directly into ``app/src/main/assets/gallery/<id>.jpg`` at
   1536x1536. Each scene is a full-canvas composition (sunset mountains, night
   city, lighthouse, fox, desert, planets, mandala, koi, balloons, snow cabin,
   colour field, meadow, cat, robot) so every jigsaw piece has unique content.
2. Every picture is normalized through the same center-square-crop / resize /
   JPEG q85 path at ``app/src/main/assets/gallery/<id>.jpg``.
3. ``gallery.json`` (14 entries: id, file, titleZh, titleEn, license, source,
   seedRecommendation) is written next to the images.

Run the generators with any Python 3 that has Pillow installed
(``python3 -m pip install pillow`` or ``uv run --with pillow``):

    python3 tools/gen_puzzle_art.py
    python3 tools/build_gallery.py

Verification (``--check``) uses the Python STANDARD LIBRARY ONLY (struct parses
JPEG/PNG dimensions) and is the CI / acceptance gate:

    python3 -I tools/build_gallery.py --check

The script contains no machine-specific absolute paths; the repository root is
derived from this file's location.
"""

from __future__ import annotations

import json
import struct
import sys
from pathlib import Path

TARGET_SIZE = 1536
JPEG_QUALITY = 85
MAX_FILE_BYTES = 2 * 1024 * 1024
COPY_DATE = "2026-12-04"
MODIFICATION_NOTE = "center square crop + resize to 1536 + JPEG q85"

CC0 = "CC0-1.0"
MIT = "MIT"

# The single source of truth for the 14 bundled pictures. Every entry is an
# original procedural scene rendered by tools/gen_puzzle_art.py (committed
# Pillow primitives, deterministic seeds, MIT); the ids are the stable keys
# shared with the Kotlin i18n table (PuzzleStrings.galleryImageTitle) and the
# screenshot fixtures. Titles are the neutral bilingual names.
GALLERY: list[dict] = [
    {
        "id": "sunset-mountains",
        "original": True,
        "titleZh": "日落群山",
        "titleEn": "Sunset Mountains",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, sunset-mountains renderer), MIT",
        "seedRecommendation": 88213,
    },
    {
        "id": "night-city",
        "original": True,
        "titleZh": "夜城灯火",
        "titleEn": "Night City",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, night-city renderer), MIT",
        "seedRecommendation": 88214,
    },
    {
        "id": "ocean-lighthouse",
        "original": True,
        "titleZh": "海港灯塔",
        "titleEn": "Lighthouse Bay",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, ocean-lighthouse renderer), MIT",
        "seedRecommendation": 88215,
    },
    {
        "id": "forest-fox",
        "original": True,
        "titleZh": "林间狐狸",
        "titleEn": "Forest Fox",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, forest-fox renderer), MIT",
        "seedRecommendation": 88216,
    },
    {
        "id": "desert-cactus",
        "original": True,
        "titleZh": "沙漠星夜",
        "titleEn": "Desert Cactus",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, desert-cactus renderer), MIT",
        "seedRecommendation": 88217,
    },
    {
        "id": "space-planets",
        "original": True,
        "titleZh": "星际行星",
        "titleEn": "Planet Voyage",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, space-planets renderer), MIT",
        "seedRecommendation": 88218,
    },
    {
        "id": "mandala",
        "original": True,
        "titleZh": "几何曼陀罗",
        "titleEn": "Geometric Mandala",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, mandala renderer), MIT",
        "seedRecommendation": 88219,
    },
    {
        "id": "koi-pond",
        "original": True,
        "titleZh": "锦鲤池塘",
        "titleEn": "Koi Pond",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, koi-pond renderer), MIT",
        "seedRecommendation": 88220,
    },
    {
        "id": "balloons",
        "original": True,
        "titleZh": "热气球田野",
        "titleEn": "Balloon Fields",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, balloons renderer), MIT",
        "seedRecommendation": 88221,
    },
    {
        "id": "snow-cabin",
        "original": True,
        "titleZh": "雪夜小屋",
        "titleEn": "Snow Cabin",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, snow-cabin renderer), MIT",
        "seedRecommendation": 88222,
    },
    {
        "id": "color-field",
        "original": True,
        "titleZh": "抽象色场",
        "titleEn": "Colour Field",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, color-field renderer), MIT",
        "seedRecommendation": 88223,
    },
    {
        "id": "flower-meadow",
        "original": True,
        "titleZh": "繁花野地",
        "titleEn": "Flower Meadow",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, flower-meadow renderer), MIT",
        "seedRecommendation": 88224,
    },
    {
        "id": "ginger-cat",
        "original": True,
        "titleZh": "橘猫",
        "titleEn": "Ginger Cat",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, ginger-cat renderer), MIT",
        "seedRecommendation": 88225,
    },
    {
        "id": "little-robot",
        "original": True,
        "titleZh": "小机器人",
        "titleEn": "Little Robot",
        "license": MIT,
        "source": "Original procedural illustration by tools/gen_puzzle_art.py (fixed seed 20261204, little-robot renderer), MIT",
        "seedRecommendation": 88226,
    },
]


VALID_LICENSES = {CC0, MIT}


def repo_root() -> Path:
    return Path(__file__).resolve().parent.parent


def gallery_dir(root: Path) -> Path:
    return root / "app" / "src" / "main" / "assets" / "gallery"


def src_dir(root: Path) -> Path:
    return root / "tools" / "gallery-src"


# ---------------------------------------------------------------------------
# stdlib image dimension parsing (JPEG + PNG), used by --check and reusable
# ---------------------------------------------------------------------------

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def image_dimensions(path: Path) -> tuple[int, int]:
    """Return (width, height) for a JPEG/PNG using only struct + file reads."""
    with path.open("rb") as f:
        signature = f.read(8)
        if signature == PNG_SIGNATURE:
            f.read(4)  # IHDR chunk length
            chunk_type = f.read(4)
            if chunk_type != b"IHDR":
                raise ValueError(f"{path}: expected IHDR first, got {chunk_type!r}")
            width, height = struct.unpack(">II", f.read(8))
            return width, height
        if signature[:2] == b"\xff\xd8":
            return _jpeg_dimensions(f)
    raise ValueError(f"{path}: unsupported image format (not JPEG/PNG)")


def _jpeg_dimensions(f) -> tuple[int, int]:
    f.seek(2)  # skip SOI marker bytes already consumed via signature read
    while True:
        marker_byte = f.read(1)
        if not marker_byte:
            raise ValueError("truncated JPEG: no marker")
        if marker_byte != b"\xff":
            # Padding / stray byte before a marker; resync.
            continue
        while True:
            b = f.read(1)
            if b == b"\xff":
                continue
            break
        if not b:
            raise ValueError("truncated JPEG: marker")
        marker = b[0]
        # Standalone markers without a length segment.
        if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
            continue
        length_bytes = f.read(2)
        if len(length_bytes) < 2:
            raise ValueError("truncated JPEG: segment length")
        segment_len = struct.unpack(">H", length_bytes)[0]
        # SOF0..SOF15 except DHT (C4), JPG (C8), DAC (CC) carry dimensions.
        if 0xC0 <= marker <= 0xCF and marker not in (0xC4, 0xC8, 0xCC):
            f.read(1)  # precision
            height, width = struct.unpack(">HH", f.read(4))
            return width, height
        if segment_len < 2:
            raise ValueError("bad JPEG segment length")
        f.seek(segment_len - 2, 1)


# ---------------------------------------------------------------------------
# build
# ---------------------------------------------------------------------------

def build(root: Path) -> int:
    try:
        from PIL import Image  # lazy: --check stays stdlib-only
    except ImportError:
        print("Pillow is required for the build mode. Run:\n"
              "  uv run --with pillow python3 tools/build_gallery.py", file=sys.stderr)
        return 2

    out_dir = gallery_dir(root)
    out_dir.mkdir(parents=True, exist_ok=True)
    sources = src_dir(root)

    manifest_images = []
    for entry in GALLERY:
        gid = entry["id"]
        target = out_dir / f"{gid}.jpg"
        if entry.get("original"):
            # gen_puzzle_art.py already wrote the 1536x1536 original JPEG;
            # normalize through the same center-crop/resize/q85 path.
            source_path = target
        else:
            source_path = sources / entry["src"]
        if not source_path.exists():
            print(f"[FAIL] missing source for {gid}: {source_path}", file=sys.stderr)
            return 1

        with Image.open(source_path) as opened:
            img = opened.convert("RGB")
            w, h = img.size
            side = min(w, h)
            left = (w - side) // 2
            top = (h - side) // 2
            img = img.crop((left, top, left + side, top + side))
            if side != TARGET_SIZE:
                img = img.resize((TARGET_SIZE, TARGET_SIZE), Image.LANCZOS)
            img.save(target, "JPEG", quality=JPEG_QUALITY, optimize=True, subsampling=2)

        manifest_images.append({
            "id": gid,
            "file": f"{gid}.jpg",
            "titleZh": entry["titleZh"],
            "titleEn": entry["titleEn"],
            "license": entry["license"],
            "source": entry["source"],
            "seedRecommendation": entry["seedRecommendation"],
        })
        size_kb = target.stat().st_size // 1024
        print(f"[build] {gid:16s} -> {target.name} {TARGET_SIZE}x{TARGET_SIZE} q{JPEG_QUALITY} {size_kb} KiB")

    manifest = {
        "schemaVersion": 1,
        "generatedAt": COPY_DATE,
        "targetSize": TARGET_SIZE,
        "jpegQuality": JPEG_QUALITY,
        "images": manifest_images,
    }
    manifest_path = out_dir / "gallery.json"
    manifest_path.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"[build] wrote {manifest_path} with {len(manifest_images)} entries")
    print("[build] now run: python3 -I tools/build_gallery.py --check")
    return 0


# ---------------------------------------------------------------------------
# check (stdlib only)
# ---------------------------------------------------------------------------

def check(root: Path) -> int:
    failures: list[str] = []
    out_dir = gallery_dir(root)
    credits_path = root / "ASSET_CREDITS.md"

    manifest_path = out_dir / "gallery.json"
    if not manifest_path.exists():
        print(f"[FAIL] {manifest_path} missing; run the build first")
        return 1
    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        print(f"[FAIL] gallery.json is not valid JSON: {exc}")
        return 1

    images = manifest.get("images")
    if not isinstance(images, list):
        print("[FAIL] gallery.json has no 'images' array")
        return 1
    if len(images) != 14:
        failures.append(f"gallery.json must contain 14 entries, found {len(images)}")

    ids = [item.get("id") for item in images]
    if len(set(ids)) != len(ids):
        failures.append(f"gallery.json ids are not unique: {ids}")

    credits_text = credits_path.read_text(encoding="utf-8") if credits_path.exists() else ""
    if not credits_text:
        failures.append("ASSET_CREDITS.md missing or empty")

    catalog_ids = [entry["id"] for entry in GALLERY]
    if set(ids) != set(catalog_ids):
        failures.append(
            f"gallery.json id set {sorted(set(ids))} != catalog {sorted(set(catalog_ids))}"
        )

    for item in images:
        gid = item.get("id", "<unknown>")
        for field in ("file", "titleZh", "titleEn", "license", "source"):
            if not str(item.get(field, "")).strip():
                failures.append(f"{gid}: gallery.json field '{field}' is blank")
        license_value = item.get("license")
        if license_value not in VALID_LICENSES:
            failures.append(f"{gid}: license {license_value!r} not in {sorted(VALID_LICENSES)}")
        seed = item.get("seedRecommendation")
        if seed is not None and (not isinstance(seed, int) or seed <= 0):
            failures.append(f"{gid}: seedRecommendation must be a positive integer or null")

        file_name = item.get("file", f"{gid}.jpg")
        image_path = out_dir / file_name
        if not image_path.exists():
            failures.append(f"{gid}: asset file missing: {image_path.name}")
            continue
        try:
            width, height = image_dimensions(image_path)
            if (width, height) != (TARGET_SIZE, TARGET_SIZE):
                failures.append(f"{gid}: dimensions {width}x{height} != {TARGET_SIZE}x{TARGET_SIZE}")
        except (ValueError, OSError) as exc:
            failures.append(f"{gid}: cannot parse image header: {exc}")
        size = image_path.stat().st_size
        if size >= MAX_FILE_BYTES:
            failures.append(f"{gid}: file too large: {size} bytes (limit {MAX_FILE_BYTES})")
        if credits_text and gid not in credits_text:
            failures.append(f"{gid}: ASSET_CREDITS.md does not register id '{gid}'")

    # Every catalog id must also have a credits line even if manifest drifted.
    for gid in catalog_ids:
        if credits_text and gid not in credits_text:
            failures.append(f"ASSET_CREDITS.md missing registration for {gid}")

    if failures:
        print(f"[CHECK] FAIL ({len(failures)} problem(s)):")
        for failure in failures:
            print(f"  - {failure}")
        return 1

    print(f"[CHECK] PASS: 14 gallery entries, unique ids, licenses {sorted(VALID_LICENSES)},")
    print(f"        all {TARGET_SIZE}x{TARGET_SIZE} JPEGs < 2 MiB, gallery.json and ASSET_CREDITS.md consistent.")
    return 0


def main(argv: list[str]) -> int:
    root = repo_root()
    if "--check" in argv:
        return check(root)
    if "--help" in argv or "-h" in argv:
        print(__doc__)
        return 0
    return build(root)


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
