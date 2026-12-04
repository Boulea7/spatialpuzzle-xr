#!/usr/bin/env python3
"""Cross-consistency tests for the bundled 14-scene gallery catalog.

Runs under the repository gate ``python3 -I -m unittest discover -s tools`` with
the SYSTEM python (which has no Pillow), so this module is stdlib-only: it loads
``build_gallery.py`` via importlib (its check helpers are stdlib-only) and parses
``gen_puzzle_art.py`` with ``ast`` instead of importing Pillow.

It pins the contract introduced by the distinctive-scene library revision:
the Pillow scene registry, the build catalog, ``gallery.json``, the packaged
JPEG files (1536x1536, per-file < 2 MiB, total <= 8 MiB) and ASSET_CREDITS.md
all agree on the same 14 ids.
"""

from __future__ import annotations

import ast
import importlib.util
import json
import unittest
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
ROOT = TOOLS_DIR.parent
GALLERY_DIR = ROOT / "app" / "src" / "main" / "assets" / "gallery"


def load_build_gallery():
    spec = importlib.util.spec_from_file_location("build_gallery_under_test",
                                                 TOOLS_DIR / "build_gallery.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)  # type: ignore[union-attr]
    return module


BG = load_build_gallery()


def scene_ids_from_generator() -> tuple[list[str], set[str]]:
    """Return (SCENE_IDS literal order, set of @scene("id") decorator ids)."""
    tree = ast.parse((TOOLS_DIR / "gen_puzzle_art.py").read_text(encoding="utf-8"))
    scene_list: list[str] = []
    decorator_ids: set[str] = set()
    for node in ast.walk(tree):
        if isinstance(node, ast.AnnAssign) and isinstance(node.target, ast.Name) \
                and node.target.id == "SCENE_IDS" and node.value is not None:
            scene_list = list(ast.literal_eval(node.value))
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
            for dec in node.decorator_list:
                if isinstance(dec, ast.Call) and isinstance(dec.func, ast.Name) \
                        and dec.func.id == "scene":
                    if dec.args and isinstance(dec.args[0], ast.Constant):
                        decorator_ids.add(str(dec.args[0].value))
    return scene_list, decorator_ids


class GalleryCatalogConsistencyTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.catalog = BG.GALLERY
        cls.manifest = json.loads((GALLERY_DIR / "gallery.json").read_text(encoding="utf-8"))
        cls.credits = (ROOT / "ASSET_CREDITS.md").read_text(encoding="utf-8")
        cls.generator_ids, cls.decorator_ids = scene_ids_from_generator()

    def test_catalog_has_14_unique_original_mit_scenes(self) -> None:
        ids = [entry["id"] for entry in self.catalog]
        self.assertEqual(14, len(ids))
        self.assertEqual(len(ids), len(set(ids)))
        for entry in self.catalog:
            self.assertTrue(entry.get("original"), f"{entry['id']} must be an original scene")
            self.assertEqual("MIT", entry["license"], f"{entry['id']} must be MIT")
            self.assertTrue(entry["titleZh"].strip() and entry["titleEn"].strip())
            self.assertIn("tools/gen_puzzle_art.py", entry["source"])
            self.assertGreater(entry["seedRecommendation"], 0)

    def test_generator_scene_ids_match_catalog_order(self) -> None:
        catalog_ids = [entry["id"] for entry in self.catalog]
        # The SCENE_IDS list is the ordered render registry and must equal the
        # build catalog order; every id must also have a @scene renderer.
        self.assertEqual(catalog_ids, self.generator_ids)
        self.assertEqual(set(catalog_ids), self.decorator_ids)

    def test_manifest_matches_catalog_ids_and_titles(self) -> None:
        images = self.manifest["images"]
        self.assertEqual(14, len(images))
        self.assertEqual([e["id"] for e in self.catalog], [i["id"] for i in images])
        by_id = {e["id"]: e for e in self.catalog}
        for image in images:
            entry = by_id[image["id"]]
            self.assertEqual(f"{image['id']}.jpg", image["file"])
            self.assertEqual(entry["titleZh"], image["titleZh"])
            self.assertEqual(entry["titleEn"], image["titleEn"])
            self.assertEqual(entry["license"], image["license"])
            self.assertEqual(entry["seedRecommendation"], image["seedRecommendation"])

    def test_packaged_files_are_1536_jpegs_under_limits(self) -> None:
        total = 0
        for image in self.manifest["images"]:
            path = GALLERY_DIR / image["file"]
            self.assertTrue(path.exists(), f"missing {path}")
            width, height = BG.image_dimensions(path)
            self.assertEqual((BG.TARGET_SIZE, BG.TARGET_SIZE), (width, height),
                             f"{image['id']} dimensions {width}x{height}")
            size = path.stat().st_size
            self.assertLess(size, BG.MAX_FILE_BYTES, f"{image['id']} too large")
            total += size
        self.assertLessEqual(total, 8 * 1024 * 1024,
                             f"gallery total {total} bytes exceeds 8 MiB budget")

    def test_credits_register_every_scene(self) -> None:
        for entry in self.catalog:
            self.assertIn(entry["id"], self.credits,
                          f"ASSET_CREDITS.md missing {entry['id']}")
        self.assertIn("MIT", self.credits)
        self.assertIn("gen_puzzle_art.py", self.credits)


if __name__ == "__main__":
    unittest.main()
