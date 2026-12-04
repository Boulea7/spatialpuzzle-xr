# ASSET_CREDITS.md — SpatialPuzzle 内置素材台账

本文件逐文件登记 `app/src/main/assets/gallery/` 中 14 张内置拼图图片的来源、
许可、复制日期与修改说明。所有内置图片要么来自本机已核验许可的
`pico-asset-library`（CC0-1.0），要么是本项目用仓内脚本固定随机种子生成的
原创作品（MIT）。不包含任何第三方游戏/影视 IP 的名称、角色或美术。

- 台账核对命令：`python3 -I tools/build_gallery.py --check`（仅标准库解析
  JPEG/PNG 尺寸，校验 14 个文件、`gallery.json` 条数/许可与本台账一一对应）。
- 构建命令：`uv run --offline --with pillow python3 tools/gen_puzzle_art.py`
  然后 `uv run --offline --with pillow python3 tools/build_gallery.py`。
- 复制日期统一为 **2026-12-04**（任务执行日）。
- 所有从外部来源复制的图片均经过同一修改管线：**中心正方形裁剪 + 缩放到
  1536×1536 + JPEG q85**（脚本 `tools/build_gallery.py`，可复现）。
  原始 2K 材质图本身为 2048×2048 正方形（中心裁剪为恒等裁剪，仅缩放+重编码）；
  Kenney 天空盒原图为 4096×2048 宽幅，取中心 2048×2048 正方形区域后缩放。

## CC0-1.0 来源图片（10 张）

以下 10 张图片的原始文件在 2026-12-04 从本机已核验许可的资产库
`~/Developer/Personal/pico-asset-library`（仓外只读位置；绝对路径不入库）
复制到仓外暂存目录 `tools/gallery-src/`（该目录已加入 `.gitignore`，
不提交原始大文件），再由 `tools/build_gallery.py` 处理为包内 1536×1536 JPEG。

### bricks051 — 红砖墙纹理 / Red Brick Wall

- 包内文件：`app/src/main/assets/gallery/bricks051.jpg`（1536×1536 JPEG q85）
- 原始文件：`ambientcg/Bricks051/Bricks051_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=Bricks051`（站点首页 `https://ambientcg.com/`）
- 作者/发布方：ambientCG（ ambientCG 材质库）
- 许可：**Creative Commons Zero v1.0 Universal (CC0-1.0)**；ambientCG 在
  `ambientcg/LICENSE_NOTES.md` 声明全部材质以 CC0 1.0 发布
  （法律文本 `https://creativecommons.org/publicdomain/zero/1.0/legalcode`）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85（原图为正方形，裁剪恒等）

### bricks059 — 暖褐砖墙 / Warm Brown Bricks

- 包内文件：`app/src/main/assets/gallery/bricks059.jpg`
- 原始文件：`ambientcg/Bricks059/Bricks059_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=Bricks059`
- 许可：**CC0-1.0**（同 ambientCG LICENSE_NOTES）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85

### bricks060 — 灰调砖墙 / Grey Bricks

- 包内文件：`app/src/main/assets/gallery/bricks060.jpg`
- 原始文件：`ambientcg/Bricks060/Bricks060_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=Bricks060`
- 许可：**CC0-1.0**（同 ambientCG LICENSE_NOTES）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85

### carpet012 — 编织地毯 / Woven Carpet

- 包内文件：`app/src/main/assets/gallery/carpet012.jpg`
- 原始文件：`ambientcg/Carpet012/Carpet012_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=Carpet012`
- 许可：**CC0-1.0**（同 ambientCG LICENSE_NOTES）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85

### fabric004 — 织物纹理 / Fabric Weave

- 包内文件：`app/src/main/assets/gallery/fabric004.jpg`
- 原始文件：`ambientcg/Fabric004/Fabric004_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=Fabric004`
- 许可：**CC0-1.0**（同 ambientCG LICENSE_NOTES）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85

### diamondplate — 花纹钢板 / Diamond Plate

- 包内文件：`app/src/main/assets/gallery/diamondplate.jpg`
- 原始文件：`ambientcg/DiamondPlate008C/DiamondPlate008C_2K-JPG_Color.jpg`（2048×2048）
- 原始来源：ambientCG，`https://ambientcg.com/view?id=DiamondPlate008C`
- 许可：**CC0-1.0**（同 ambientCG LICENSE_NOTES）
- 复制日期：2026-12-04
- 修改说明：中心裁剪 + 缩 1536 + JPEG q85

### galaxy — 银河星野 / Galaxy Field

- 包内文件：`app/src/main/assets/gallery/galaxy.jpg`
- 原始文件：`kenney/skyboxes-space/Skyboxes/skybox-space-galaxy.png`（4096×2048 PNG）
- 原始来源：Kenney — Skyboxes Space，`https://kenney.nl/assets/skyboxes-space`（站点 `https://kenney.nl/`）
- 作者/发布方：Kenney（www.kenney.nl）；包内 `License.txt` 写明
  “License: (Creative Commons Zero, CC0)”，`http://creativecommons.org/publicdomain/zero/1.0/`
- 许可：**CC0-1.0**
- 复制日期：2026-12-04
- 修改说明：宽幅原图取中心正方形（2048×2048）裁剪 + 缩 1536 + JPEG q85

### nebula — 彩色星云 / Color Nebula

- 包内文件：`app/src/main/assets/gallery/nebula.jpg`
- 原始文件：`kenney/skyboxes-space/Skyboxes/skybox-space-nebula.png`（4096×2048 PNG）
- 原始来源：Kenney — Skyboxes Space，`https://kenney.nl/assets/skyboxes-space`
- 许可：**CC0-1.0**（Kenney 包内 License.txt）
- 复制日期：2026-12-04
- 修改说明：中心正方形裁剪（2048×2048）+ 缩 1536 + JPEG q85

### band — 星带 / Star Band

- 包内文件：`app/src/main/assets/gallery/band.jpg`
- 原始文件：`kenney/skyboxes-space/Skyboxes/skybox-space-band.png`（4096×2048 PNG）
- 原始来源：Kenney — Skyboxes Space，`https://kenney.nl/assets/skyboxes-space`
- 许可：**CC0-1.0**（Kenney 包内 License.txt）
- 复制日期：2026-12-04
- 修改说明：中心正方形裁剪（2048×2048）+ 缩 1536 + JPEG q85

### day — 晴空云带 / Day Sky

- 包内文件：`app/src/main/assets/gallery/day.jpg`
- 原始文件：`kenney/skyboxes-space/Skyboxes/skybox-space-day.png`（4096×2048 PNG）
- 原始来源：Kenney — Skyboxes Space，`https://kenney.nl/assets/skyboxes-space`
- 许可：**CC0-1.0**（Kenney 包内 License.txt）
- 复制日期：2026-12-04
- 修改说明：中心正方形裁剪（2048×2048）+ 缩 1536 + JPEG q85

## 本项目原创生成图片（4 张，MIT）

以下 4 张图片由本项目脚本 `tools/gen_puzzle_art.py` 用 Pillow 与固定随机种子
（`SEED = 20261204`）逐像素/确定性绘制生成，脚本头注明可复现；
生成的 1536×1536 原图再经 `tools/build_gallery.py` 统一为 q85 JPEG。
原创作品随产品代码以 **MIT License, Copyright (c) 2026 Boulea7** 发布
（见仓根 `LICENSE`）。配色与 SPEC §5.1 品牌色板一致，不含任何第三方素材。

### ripple-cyan — 青蓝波纹 / Cyan Ripples

- 包内文件：`app/src/main/assets/gallery/ripple-cyan.jpg`（1536×1536 JPEG q85）
- 生成脚本：`tools/gen_puzzle_art.py`（函数 `gen_ripple_cyan`，固定种子 20261204）
- 画面：`#2F6FED` 拼图蓝到 `#38BDF8` 青蓝的正弦同心波纹，带确定性角向扰动与亮纹
- 许可：**MIT**（原创）
- 生成/复制日期：2026-12-04
- 修改说明：脚本直接生成 1536×1536；`build_gallery.py` 中心裁剪（恒等）+ JPEG q85 归一化

### wood-rings — 暖木年轮 / Warm Wood Rings

- 包内文件：`app/src/main/assets/gallery/wood-rings.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（函数 `gen_wood_rings`，固定种子 20261204）
- 画面：`#B07A45` 暖木棕与 `#E0A93B` 暖金的偏心年轮，含确定性谐波畸变、木纹颗粒与木心裂纹
- 许可：**MIT**（原创）
- 生成/复制日期：2026-12-04
- 修改说明：脚本直接生成 1536×1536；`build_gallery.py` 中心裁剪（恒等）+ JPEG q85 归一化

### pine-grid — 松绿方格 / Pine Grid

- 包内文件：`app/src/main/assets/gallery/pine-grid.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（函数 `gen_pine_grid`，固定种子 20261204）
- 画面：`#2E9E6B` 松绿系 9×9 圆角方格阵列，每格确定性的高光/阴影与内纹（方块/圆点/描边）
- 许可：**MIT**（原创）
- 生成/复制日期：2026-12-04
- 修改说明：脚本直接生成 1536×1536；`build_gallery.py` 中心裁剪（恒等）+ JPEG q85 归一化

### violet-gold-orbit — 紫金星轨 / Violet Gold Orbits

- 包内文件：`app/src/main/assets/gallery/violet-gold-orbit.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（函数 `gen_violet_gold_orbit`，固定种子 20261204）
- 画面：深紫底（`#1B0E33`/`#3B1F5E`）上的 `#E0A93B`/`#F2D07A` 金色旋转轨道、
  中心金色行星、轨道星体、确定性星点与十字星光
- 许可：**MIT**（原创）
- 生成/复制日期：2026-12-04
- 修改说明：脚本直接生成 1536×1536；`build_gallery.py` 中心裁剪（恒等）+ JPEG q85 归一化

## 台账维护规则

1. 新增内置图片必须先确认许可（CC0-1.0 / 原创 MIT / 其他宽松许可），并在本文件
   逐文件登记 id、标题、来源 URL、许可、复制日期与修改说明。
2. `gallery.json` 的 14 条记录与 `app/src/main/assets/gallery/` 文件、本台账三者
   必须一一对应；`GalleryManifestTest` 与 `python3 -I tools/build_gallery.py --check`
   会强制校验。
3. 不引入平台许可（如 Pexels/Unsplash 平台许可）照片作为随包再分发素材；
   真实照片需求由用户本地导入通道覆盖（图片只存应用私有目录，不上传）。
4. 音效素材台账将在音频工作包追加到本文件（`app/src/main/assets/audio/`）。
