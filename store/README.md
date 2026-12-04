# store/ — SpatialPuzzle 商店与 R1001 物料

本目录物料全部由 `tools/make_icon.py`（Pillow，原创几何 + 随仓 Noto Sans SC OFL
字体）生成，可复现；产物入库后 Android 构建与 Vibe Lab 校验不依赖 Pillow。

| 文件 | 规格 | 用途 |
| --- | --- | --- |
| `icon-1024.jpg` | 1024×1024 JPG ≤4 MiB | Vibe Lab / 商店图标 |
| `square-poster-1024.jpg` | 1024×1024 JPG ≤5 MiB | PICO Space Program 方海报 |
| `poster-2560x1440.jpg` | 2560×1440 JPG ≤5 MiB | 宽海报（标题「把照片拼回房间」） |
| `detail-1.jpg` | 2560×1440 JPG ≤5 MiB | WP1 原创品牌帧；WP8 起替换为真实 Compose/真机截图合成 |
| `screens/real-*.png` | Roborazzi 渲染 | `:app:recordStoreScreens` 产出的真实 Compose 骨架截图（W1/W2 × 中英） |

R1001 三层图标与 SDF 掩码在 `app/src/main/res/drawable/icon_3d_layer_{0,1,2}.png`
与 `icon_3d_sdf_{0,1,2}.png`，启动器图标在
`app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png`；
`app/src/main/res/values/drawables_3d.xml` 声明 `icon.3d.list` / `icon.sdf.list`。

品牌色板（SPEC §5.1）：暖纸底 `#F7F2E7`、棋盘底 `#EFE6D2`、拼图蓝 `#2F6FED`、
松绿对位 `#2E9E6B`、候选青蓝 `#38BDF8`、提示暖橙 `#E8833A`、完成金 `#E0A93B`、
深棕墨 `#2B2620`、深色系 `#211C16`。所有图形为原创，不含任何第三方游戏/影视 IP
名称、角色或美术；合规由 `scripts/check-ip-gate.sh` 门禁。
