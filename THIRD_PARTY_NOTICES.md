# THIRD_PARTY_NOTICES.md — SpatialPuzzle 第三方声明

SpatialPuzzle（空间拼图，包名 `io.github.boulea7.spatialpuzzle`）由 Boulea7
于 2026 年开发，产品代码与本项目原创素材以 **MIT License** 发布
（Copyright (c) 2026 Boulea7，全文见仓根 `LICENSE`）。

本文件登记构建与运行时依赖、随仓素材与字体的许可证。本仓库不提交任何第三方
专有 SDK 二进制；所有依赖由 Gradle 在构建时从配置的 Maven 仓库拉取。

## 1. 本项目许可证

- 产品 Kotlin/Compose 代码、`tools/` 下脚本（含 `tools/gen_puzzle_art.py`、
  `tools/build_gallery.py`、`tools/make_icon.py`、`tools/gen_puzzle_audio.py`
  等）、14 张原创场景图片（`app/src/main/assets/gallery/<id>.jpg`：
  sunset-mountains、night-city、ocean-lighthouse、forest-fox、desert-cactus、
  space-planets、mandala、koi-pond、balloons、snow-cabin、color-field、
  flower-meadow、ginger-cat、little-robot）与合成音效 `complete_arpeggio.wav`：
  **MIT License, Copyright (c) 2026 Boulea7**。

## 2. 平台与开源依赖

| 依赖 | 锁定版本 | 用途 | 许可证 |
| --- | --- | --- | --- |
| Kotlin stdlib / Kotlin Gradle 插件 / Compose Compiler | 2.1.20 | 语言与 Compose | Apache License 2.0（Kotlin 由 JetBrains 发布） |
| Android Gradle Plugin | 8.13.2 | 构建 | Apache License 2.0（Google） |
| `androidx.core:core-ktx` | 1.13.0 | Android KTX 扩展 | Apache License 2.0 |
| `androidx.annotation:annotation` | 1.7.0 | 注解 | Apache License 2.0 |
| `androidx.appcompat:appcompat` | 1.6.1 | 兼容 Activity | Apache License 2.0 |
| `androidx.exifinterface:exifinterface` | 1.3.6 | 导入图片 EXIF 方向读取（WP5 图片管线） | Apache License 2.0 |
| AndroidX Activity / Compose 等传递依赖 | 随上述 BOM/依赖解析 | Photo Picker 契约、Compose 运行时 | Apache License 2.0 |
| `junit:junit` | 4.13.2 | 仅测试（JVM 单测，不进 APK） | Eclipse Public License 1.0 |
| `org.json:json` | 20240303 | 仅测试（真实 org.json；运行时使用 Android 内置 org.json） | Public Domain（JSON-java，Stleary） |
| Roborazzi / Robolectric / `androidx.test:core` | 1.49.0 / 4.18.1 / 1.6.1 | 仅 JVM 截图与仪器测试 | Apache License 2.0 / MIT（各自项目） |

Apache License 2.0 全文：`https://www.apache.org/licenses/LICENSE-2.0`。
JUnit EPL-1.0：`https://www.eclipse.org/legal/epl-1.0/`。
org.json（JSON-java）许可证声明：`https://github.com/stleary/JSON-java/blob/master/LICENSE`
（Public Domain）。

## 3. PICO Spatial SDK（专有，不入库二进制）

- 坐标：`com.pico.spatial:bom:6.3.4` 及 `com.pico.spatial.core`、
  `com.pico.spatial.foundation`、`com.pico.spatial.ui.platform`、
  `com.pico.spatial.ui.foundation`、`com.pico.spatial.ui.design`、
  `com.pico.spatial.ui.sense`、`com.pico.spatial.ui.tracking`。
- 许可证：**PICO Developer Platform Agreement / PICO Spatial SDK EULA（专有）**，
  不是 OSI 开源许可。AAR 由 Gradle 从 PICO 的 Maven 仓库
  （`https://artifact.bytedance.com/repository/Volcengine`）在构建时拉取；
  本 Git 仓库不提交 SDK 的 `.aar`/`.so` 二进制（`.gitignore` 排除 `*.aar`）。
- 开发者协议：`https://developer-cn.picoxr.com/agreement/`。
- 应用对 SDK 的使用遵循该协议；面板模式功能不依赖任何运行时权限，MR 房间模式
  （后续工作包）仅在用户进入时申请 `com.picovr.permission.SPATIAL_DATA`。

## 4. 内置图片与音频素材

- 当前打包的 **14 张内置图片全部为本项目原创 Pillow 场景插画（MIT）**，
  由 `tools/gen_puzzle_art.py` 固定种子绘制、`tools/build_gallery.py` 归一为
  1536×1536 JPEG q85；逐图标题、画面与生成函数见 **`ASSET_CREDITS.md`**。
- 首个构建版本曾打包 10 张 CC0-1.0 图片（6 张 ambientCG 材质 + 4 张 Kenney
  Skyboxes Space 天空盒）与 4 张抽象生成图；视觉评审发现无缝纹理切片后内容
  近似、不可玩，已整体替换为上述 14 张场景。旧 CC0 来源 URL 与台账保留在
  `ASSET_CREDITS.md` 历史说明与 git 历史中。CC0 1.0 法律文本：
  `https://creativecommons.org/publicdomain/zero/1.0/legalcode`。
- 音频（WP9，逐文件台账见 `ASSET_CREDITS.md`「音频素材」表）：
  - 8 条 Kenney **CC0-1.0** OGG：`click_001.ogg`、`click_003.ogg`、
    `select_001.ogg`、`drop_001.ogg`、`confirmation_001.ogg`、
    `switch_001.ogg`、`confirmation_004.ogg`（Kenney **Interface Sounds** 包，
    `https://kenney.nl/assets/interface-sounds`）与
    `impactWood_medium_000.ogg`（Kenney **Impact Sounds** 包，
    `https://kenney.nl/assets/impact-sounds`）。来源资产库
    `~/Developer/Personal/pico-asset-library/kenney/` 的 `LICENSE_NOTES.md`
    与各包 `License.txt` 均声明 CC0-1.0；复制后 SHA-256 与源文件一致。
    Kenney 署名（非强制）：`Assets by Kenney (https://kenney.nl), released under CC0 1.0.`
  - `complete_arpeggio.wav` 由本仓 `tools/gen_puzzle_audio.py` 固定种子
    （20261204）以 Python 标准库合成，原创，**MIT License, Copyright (c) 2026 Boulea7**。
- 本应用不内置任何第三方游戏/影视 IP 的名称、角色、美术或音效。

## 5. 字体

- 商店物料脚本使用的 **Noto Sans SC** 字体（`tools/fonts/NotoSansSC-VF.ttf`
  或同目录 OFL 文本）由 Google/Adobe 发布，许可证为
  **SIL Open Font License 1.1**（`tools/fonts/NotoSansSC-OFL.txt`）。
  该字体仅用于仓库内物料生成脚本，不打包进 APK；应用内文字使用系统字体。

## 6. 复用的矩阵自有代码（MIT）

- 本仓壳基线、`tools/vibelab_check.py`、`tools/make_icon.py`、
  `tools/spatial-lint/` 与后续 MR 内核快照参考同矩阵的
  `focusspace-xr` / `wordspace-xr` / `tracing-table-xr` 与
  `pico-space-pro-kit`（均为 Copyright (c) 2026 Boulea7 的 MIT 代码）。
  复制进本仓的文件保留来源声明与 MIT 许可头；MR vendored 快照会在对应工作包
  记录来源路径与 commit SHA。
- WP9 触觉 helper：`app/src/main/kotlin/io/github/boulea7/spatialpuzzle/spatial/SpatialHapticFeedback.kt`
  改编自 `focusspace-xr` 的
  `app/src/main/kotlin/io/github/boulea7/focusspace/spatial/SpatialHapticFeedback.kt`
  （同模式亦见于 `wordspace-xr`），包名改为
  `io.github.boulea7.spatialpuzzle.spatial`，新增 `HapticPreset`/
  `PuzzleHapticPresets` 与 `lock()`/`complete()` 双脉冲；保留 MIT 头
  （Copyright (c) 2026 Boulea7）。
- WP9 MR 纯 Kotlin 几何内核（`app/src/main/kotlin/io/github/boulea7/spatialpuzzle/mr/vendored/`）：
  - `measure/Geometry.kt` 复制自 `tracing-table-xr`
    `app/src/main/kotlin/dev/spacepro/measure/Geometry.kt`，来源 git HEAD
    `6223af34aed4cf79429edf750eaa26dbd5cac621`（任务时干净树）；该文件本身
    源自 `pico-space-pro-kit/examples/spatial-measure` commit `114d087`，
    自带 MIT 头。包名改为 `io.github.boulea7.spatialpuzzle.mr.vendored.measure`，
    逻辑不变。
  - `tracing/TraceGeometry.kt` 复制自同一 `tracing-table-xr` SHA
    `6223af34aed4cf79429edf750eaa26dbd5cac621` 的
    `app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt`；包名改为
    `io.github.boulea7.spatialpuzzle.mr.vendored.tracing`，import 重指 vendored
    measure 包，诊断字符串译为英文（产品文案归双语表），几何逻辑不变。
  - 对应测试快照为 `app/src/test/kotlin/io/github/boulea7/spatialpuzzle/mr/vendored/tracing/VendoredGeometryTest.kt`
    （改编自 `TraceGeometryTest.kt`，并补平行 null / 多边形外 / 距离上限用例）。
  - 每个 vendored 源文件顶部有 `SPATIALPUZZLE-VENDOR` 头记录来源 SHA、许可与
    本文件条目。MR Stage/SpatialView 运行时代码不在 MVP 范围（需真机），
    仅落地上述纯 Kotlin 内核与 JVM 测试。

## 7. 许可证核验

- 依赖坐标与版本以 `gradle/libs.versions.toml` 为准；离线构建使用本机
  Gradle 缓存中已核验的构件。
- 新增依赖或素材时，须同步更新本文件与 `ASSET_CREDITS.md`，并通过
  `scripts/verify-licenses.sh` 与 `python3 -I tools/build_gallery.py --check`。
