# 素材台账 — SpatialPuzzle 内置图片与音效

本文件登记 `app/src/main/assets/gallery/` 中 14 张内置拼图图片与
`app/src/main/assets/audio/` 中 9 个音效文件的来源与许可。

**当前内置图库的 14 张图片全部是本项目用仓内提交的 Pillow 脚本
`tools/gen_puzzle_art.py` 以固定种子确定性绘制的原创场景插画（MIT）**，
每张都是覆盖整个 1536×1536 画布的独立场景，保证 3×3 / 4×4 / 5×5 的每一片
都有可辨识的独特内容。应用不包含任何第三方游戏/影视 IP 的名称、角色或美术。

- 图片台账核对：`python3 -I tools/build_gallery.py --check`（标准库解析
  JPEG 尺寸，校验 14 个文件、`gallery.json` 与本台账一致）。
- 重新生成（需 Pillow）：`python3 tools/gen_puzzle_art.py` 然后
  `python3 tools/build_gallery.py`；同种子两次运行产物一致。
- 所有包内图片经 `tools/build_gallery.py` 中心裁剪（正方形恒等）+ 缩放到
  1536×1536 + JPEG q85 归一化；14 张 JPEG 合计约 2.5 MiB。
- 原创图片与产品代码同以 **MIT License, Copyright (c) 2026 Boulea7** 发布
  （见 `legal/mit.txt` 与仓根 `LICENSE`）。

## 14 张原创场景图片（MIT）

| id | 中文标题 | English title | 画面内容 |
| --- | --- | --- | --- |
| `sunset-mountains` | 日落群山 | Sunset Mountains | 落日、辉光、云、飞鸟、雪顶山脊、湖面倒影、松树剪影 |
| `night-city` | 夜城灯火 | Night City | 星月夜空、三层天际线、密集亮窗、河面灯光倒影 |
| `ocean-lighthouse` | 海港灯塔 | Lighthouse Bay | 海浪、帆船、岩石岬角、红白条纹灯塔与光束 |
| `forest-fox` | 林间狐狸 | Forest Fox | 林地光束、树木框景、坐姿橘狐、蕨类、蘑菇、野花 |
| `desert-cactus` | 沙漠星夜 | Desert Cactus | 新月星空、流星、层叠沙丘、萨瓜罗仙人掌、岩石 |
| `space-planets` | 星际行星 | Planet Voyage | 星云星野、带环行星、红色行星、蓝色海洋行星、火箭 |
| `mandala` | 几何曼陀罗 | Geometric Mandala | 多层旋转对称花瓣、珠环、方框角饰与中心花芯 |
| `koi-pond` | 锦鲤池塘 | Koi Pond | 俯视池水、涟漪、睡莲与莲花、五条配色各异的锦鲤 |
| `balloons` | 热气球田野 | Balloon Fields | 四只条纹热气球、拼布农田、农舍、小路、云 |
| `snow-cabin` | 雪夜小屋 | Snow Cabin | 雪顶木屋、暖窗炊烟、雪人、雪松、栅栏、飘雪 |
| `color-field` | 抽象色场 | Colour Field | 柔边色块、圆角色块、圆环弧线、斜带与色样点阵 |
| `flower-meadow` | 繁花野地 | Flower Meadow | 蓝天白云、林线栅栏、150 朵景深野花、蝴蝶 |
| `ginger-cat` | 橘猫 | Ginger Cat | 温馨房间、窗与书架、橘色虎斑猫、毛线球与盆栽 |
| `little-robot` | 小机器人 | Little Robot | 工坊舷窗星空、齿轮货架、友好机器人与火花 |

每个场景由 `tools/gen_puzzle_art.py` 中同名 `@scene("<id>")` 渲染函数绘制，
使用 `SEED_BASE = 20261204` 加稳定序号派生的独立随机流；脚本不含机器相关
绝对路径。

### 历史 CC0 纹理（已不再打包）

首个构建版本曾打包 10 张 CC0 无缝纹理（6 张 ambientCG 材质：Bricks051/059/060、
Carpet012、Fabric004、DiamondPlate008C，来源 `https://ambientcg.com/`；
4 张 Kenney Skyboxes Space 天空盒：galaxy/nebula/band/day，来源
`https://kenney.nl/assets/skyboxes-space`）与 4 张抽象生成图。视觉评审发现
无缝纹理切成拼图后每片内容近似、不可玩，遂在 2026-12-04 整体替换为上述
14 张原创场景。旧 CC0 源文件保留在 git 历史与仓根 `ASSET_CREDITS.md` 的
早期台账中；当前 APK 不含任何外部图片素材。CC0 1.0 法律文本：
`https://creativecommons.org/publicdomain/zero/1.0/legalcode`。

## 音频素材（9 个文件）

- 8 条 Kenney **CC0-1.0** OGG（`app/src/main/assets/audio/`）：
  `click_001.ogg`、`click_003.ogg`、`select_001.ogg`、`drop_001.ogg`、
  `confirmation_001.ogg`、`switch_001.ogg`、`confirmation_004.ogg`、
  `impactWood_medium_000.ogg`，来自 Kenney Interface Sounds / Impact Sounds
  包（`https://kenney.nl`，CC0 1.0），分别用于点击、抓起、吸附、锁定、提示、
  错误与木质叠音。
- `complete_arpeggio.wav` 由本项目 `tools/gen_puzzle_audio.py` 固定种子
  （20261204）合成（C5-E5-G5-C6-E6 上行琶音），许可 **MIT**。
- 逐文件来源、增益与 SHA/容器头校验见仓根 `ASSET_CREDITS.md` 与
  `AssetLedgerTest`；本应用不使用任何第三方游戏/影视音效。

## 维护规则

1. 新增内置图片或音频必须先确认许可（CC0-1.0 / 原创 MIT / 其他宽松许可），
   并在仓根 `ASSET_CREDITS.md` 与本文件逐文件登记 id、标题、来源与许可。
2. `gallery.json` 的 14 条记录、`app/src/main/assets/gallery/` 文件与台账
   必须一一对应；`GalleryManifestTest`、`I18nCompletenessTest` 与
   `python3 -I tools/build_gallery.py --check` 强制校验。
3. 不引入平台许可（如 Pexels/Unsplash 平台许可）照片作为随包再分发素材；
   真实照片需求由用户本地导入通道覆盖（图片只存应用私有目录，不上传）。
