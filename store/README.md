# store/ — SpatialPuzzle 商店与 R1001 物料

本目录图标/方海报由 `tools/make_icon.py`（Pillow，原创几何 + 随仓 Noto Sans SC OFL
字体）生成；宽海报与详情图由 `tools/make_store_assets.py` 把 Roborazzi 真实 Compose
截图合成（`uv run --with pillow python tools/make_store_assets.py`）。产物入库后
Android 构建与 Vibe Lab 校验不依赖 Pillow。

| 文件 | 规格 | 用途 / 真实帧来源 |
| --- | --- | --- |
| `icon-1024.jpg` | 1024×1024 JPG ≤4 MiB | Vibe Lab / 商店图标（`tools/make_icon.py`） |
| `square-poster-1024.jpg` | 1024×1024 JPG ≤5 MiB | PICO Space Program 方海报（`tools/make_icon.py`） |
| `poster-2560x1440.jpg` | 2560×1440 JPG ≤5 MiB | 宽海报：标题「把照片拼回房间」+ `screens/real-desk-zh.png` 真实对局台 |
| `detail-1.jpg` | 2560×1440 JPG ≤5 MiB | W1 对局台特性帧（中文），合成自 `screens/real-desk-zh.png` |
| `detail-2.jpg` | 2560×1440 JPG ≤5 MiB | W2 图库战绩窗特性帧（中文），合成自 `screens/real-gallery-zh.png` |
| `detail-3.jpg` | 2560×1440 JPG ≤5 MiB | 设置 Subwindow / 双语 / 无障碍帧（中文），合成自 `screens/real-settings-zh.png` 的完整顶部组（语言→参考图透明度，裁剪到 2020px 干净边界；完整 720×3000 列含关于/数据区见源帧） |
| `detail-4.jpg` | 2560×1440 JPG ≤5 MiB | W1 对局台英文特性帧 + 英文卖点文案，合成自 `screens/real-desk-en.png` |
| `screens/real-desk-zh.png` | 2560×1720 | W1 对局台中文（1280×860dp @xhdpi）：日落群山 4×4 中局，棋盘居中偏左、右侧托盘与棋盘相邻，3 片已锁定，提示标记 |
| `screens/real-desk-en.png` | 2560×1720 | W1 对局台英文（同一布局与日落场景） |
| `screens/real-desk-n3-zh.png` | 2560×1720 | W1 布局回归帧：日落群山 3×3，托盘 3 列、槽位 220px，棋盘与托盘成组居中 |
| `screens/real-desk-n5-zh.png` | 2560×1720 | W1 布局回归帧：日落群山 5×5，托盘 5 列、槽位 208px（104dp），棋盘格 256px（128dp） |
| `screens/real-complete-zh.png` | 2560×1720 | W1 完成卡（日落群山 4×4 通关结算 / 新纪录 / 保存） |
| `screens/real-crop-zh.png` | 2560×1720 | W1 裁剪屏（日落群山 4:3 横裁 + 72% 正方形裁剪框） |
| `screens/real-gallery-zh.png` | 1520×1760 | W2 图库战绩窗中文（760×880dp @xhdpi）：14 张原创场景缩略图，日落群山卡含 3×3/4×4/5×5 最佳纪录 |
| `screens/real-gallery-en.png` | 1520×1760 | W2 图库战绩窗英文（14 张原创场景、英文标题） |
| `screens/real-settings-zh.png` | 720×3000 | 设置 Subwindow 中文完整滚动列（360dp 宽、1500dp 高捕获 @xhdpi；语言/主题/字号/动效/音效触觉/拼图偏好/关于/清除数据全段无裁切） |
| `screens/real-onboarding-zh.png` | 2560×1720 | 三步引导第 1 步 |
| `screens/real-capsule-zh.png` | 840×280 | 底部 Augment 状态胶囊（420×140dp @xhdpi） |
| `screens/real-*-skeleton-*.png`、`real-theme-glass-*.png` | 各自 IHDR | WP1 骨架与 WP6 主题令牌帧（历史证据，仍由截图测试产出；骨架帧内「后续工作包」文案是 WP1 脚手架阶段的真实 UI 快照，不代表 v0.1.0 交付状态） |

全部 18 张 `real-*.png`（5 张图库/设置/引导/胶囊、6 张对局台含 n3/n5
布局回归、4 张骨架、3 张主题令牌）由同一个截图测试包渲染并写入本目录：

```sh
export JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21
export ANDROID_HOME=$HOME/Library/Android/sdk
./gradlew --offline :app:recordStoreScreens
```

截图夹具直接解码 `app/src/main/assets/gallery/` 内提交的 14 张原创场景 JPEG，
切片走生产 `GalleryRepository.slicePieces`，因此商店帧与 APK 内画面一致；
普通 `testDebugUnitTest` 写到 `app/build/store-screens`，不碰 tracked 帧。
`:app:recordPuzzleScreens` 是同一过滤器/输出目录的兼容别名。
`vibelab.yaml` 的 `app.detail_images` 列 `detail-1..4.jpg` 四张 2560×1440。

商店位图（图标、方海报、宽海报、4 张详情图）在截图更新后用仓内脚本重新合成
（需要 Pillow；`python3 -m pip install pillow` 或 `uv run --with pillow`）：

```sh
python3 tools/make_icon.py
python3 tools/make_store_assets.py
```

脚本本身不含机器相关路径，任何装有 Pillow 的 Python 3 均可运行。

R1001 三层图标与 SDF 掩码在 `app/src/main/res/drawable/icon_3d_layer_{0,1,2}.png`
与 `icon_3d_sdf_{0,1,2}.png`，启动器图标在
`app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png`；
`app/src/main/res/values/drawables_3d.xml` 声明 `icon.3d.list` / `icon.sdf.list`。

品牌色板（SPEC §5.1）：暖纸底 `#F7F2E7`、棋盘底 `#EFE6D2`、拼图蓝 `#2F6FED`、
松绿对位 `#2E9E6B`、候选青蓝 `#38BDF8`、提示暖橙 `#E8833A`、完成金 `#E0A93B`、
深棕墨 `#2B2620`、深色系 `#211C16`。所有图形为原创，不含任何第三方游戏/影视 IP
名称、角色或美术；合规由 `scripts/check-ip-gate.sh` 门禁。
