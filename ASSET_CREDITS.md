# ASSET_CREDITS.md — SpatialPuzzle 内置素材台账

本文件逐文件登记 `app/src/main/assets/gallery/` 中 14 张内置拼图图片与
`app/src/main/assets/audio/` 中 9 个音效文件的来源、许可、复制日期与修改说明。
**当前内置图库的 14 张图片全部是本项目用仓内提交的 Pillow 脚本
`tools/gen_puzzle_art.py` 以固定种子确定性绘制的原创场景插画（MIT）**，
每张都是覆盖整个画布的独立场景（日落群山、夜城灯火、海港灯塔、林间狐狸、
沙漠星夜、星际行星、几何曼陀罗、锦鲤池塘、热气球田野、雪夜小屋、抽象色场、
繁花野地、橘猫、小机器人），保证任意 3×3 / 4×4 / 5×5 切片都有可辨识的独特内容。
音效为 8 条 Kenney CC0-1.0 OGG 与 1 条本项目脚本合成的 MIT WAV 完成琶音。
不包含任何第三方游戏/影视 IP 的名称、角色或美术、音效。

历史说明：首个构建版本曾打包 10 张 ambientCG / Kenney CC0 无缝纹理与 4 张
抽象生成图；视觉评审发现无缝纹理切成拼图后每片内容近似、不可玩，故在
2026-12-04 的图库修订中整体替换为上述 14 张原创场景。旧 CC0 源文件仍暂存在 git-ignored 的 `tools/gallery-src/`（不入库、不再打包）；其来源与许可台账保留在 git 历史与本文件早期版本中：ambientCG 材质 `https://ambientcg.com/`（Bricks051/059/060、Carpet012、Fabric004、DiamondPlate008C，均 CC0-1.0）与 Kenney Skyboxes Space `https://kenney.nl/assets/skyboxes-space`（galaxy/nebula/band/day，CC0-1.0）。当前 APK 不含任何外部图片素材。

- 图片台账核对命令：`python3 -I tools/build_gallery.py --check`（仅标准库解析
  JPEG/PNG 尺寸，校验 14 个文件、`gallery.json` 条数/许可与本台账一一对应）。
- 音频台账核对：`./gradlew --offline testDebugUnitTest --tests "*AssetLedgerTest"`
  （音频文件 ↔ 本台账一一对应，OGG `OggS` / WAV `RIFF....WAVE` 头断言）。
- 构建命令（需 Pillow）：`python3 tools/gen_puzzle_art.py`
  然后 `python3 tools/build_gallery.py`；两次运行同种子产出一致的 JPEG。
- 复制/生成日期统一为 **2026-12-04**（任务执行日）。
- 所有包内图片均经过同一修改管线：脚本直接绘制 1536×1536，再由 `tools/build_gallery.py` 做中心裁剪（正方形恒等）+ 缩 1536 + JPEG q85
  （`optimize=True, subsampling=2`），可复现；14 张 JPEG 合计约 2.5 MiB。

## 本项目原创场景图片（14 张，MIT）

以下 14 张图片均由 `tools/gen_puzzle_art.py` 中的场景渲染函数用 Pillow
图元（渐变、多边形、圆角矩形、椭圆、旋转图层、高斯辉光等）绘制；每个场景
使用 `SEED_BASE = 20261204` 加稳定序号派生的独立 `random.Random` 流，
脚本不含任何机器相关绝对路径，仓库根由脚本位置推导。原创作品随产品代码以
**MIT License, Copyright (c) 2026 Boulea7** 发布（见仓根 `LICENSE`），
不含任何第三方素材或 IP。

### sunset-mountains — 日落群山 / Sunset Mountains

- 包内文件：`app/src/main/assets/gallery/sunset-mountains.jpg`（1536×1536 JPEG q85）
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("sunset-mountains")`，序号 0，种子 20261204）
- 画面：紫橙渐变黄昏天空、带辉光的落日、五层粉橙云、八只飞鸟、两层带雪顶的
  锯齿山脊、湖面落日反射条纹与涟漪、两角深色松树剪影
- 许可：**MIT**（原创）；生成日期：2026-12-04

### night-city — 夜城灯火 / Night City

- 包内文件：`app/src/main/assets/gallery/night-city.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("night-city")`，序号 1）
- 画面：深蓝夜空、260 颗星与十字星光、带环形山的月亮与光晕、三层天际线
  （远/中/近建筑），大量确定性亮窗（暖黄/冷蓝）、天线与屋顶、河面灯光倒影
- 许可：**MIT**（原创）；生成日期：2026-12-04

### ocean-lighthouse — 海港灯塔 / Lighthouse Bay

- 包内文件：`app/src/main/assets/gallery/ocean-lighthouse.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("ocean-lighthouse")`，序号 2）
- 画面：晴海渐变、太阳与云、海鸥、带浪纹与泡沫的海面、右侧岩石岬角、
  红白条纹灯塔（灯室辉光与扫向左侧的光束）、左侧帆船与倒影、礁石泡沫
- 许可：**MIT**（原创）；生成日期：2026-12-04

### forest-fox — 林间狐狸 / Forest Fox

- 包内文件：`app/src/main/assets/gallery/forest-fox.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("forest-fox")`，序号 3）
- 画面：光束穿透的林地、远近树木与两侧树干框景、草地与草叶、中央坐姿
  橘狐（尖耳、白胸、白吻、绿眼、胡须、白尖大尾）、蕨类、红点蘑菇、野花与蝴蝶
- 许可：**MIT**（原创）；生成日期：2026-12-04

### desert-cactus — 沙漠星夜 / Desert Cactus

- 包内文件：`app/src/main/assets/gallery/desert-cactus.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("desert-cactus")`，序号 4）
- 画面：靛蓝到暖橙的黄昏沙漠天空、星野、新月与流星、四层起伏沙丘与
  风成波纹、四株带棱与刺的萨瓜罗仙人掌、岩石与枯灌
- 许可：**MIT**（原创）；生成日期：2026-12-04

### space-planets — 星际行星 / Planet Voyage

- 包内文件：`app/src/main/assets/gallery/space-planets.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("space-planets")`，序号 5）
- 画面：深空星野与四团彩色星云、右上带环条纹气态巨行星（环前后分层）、
  左下红色陨石坑行星与小卫星、下方蓝色海洋行星（绿大陆与云）、左上喷火火箭
- 许可：**MIT**（原创）；生成日期：2026-12-04

### mandala — 几何曼陀罗 / Geometric Mandala

- 包内文件：`app/src/main/assets/gallery/mandala.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("mandala")`，序号 6）
- 画面：深紫底上的多层旋转对称曼陀罗：外圈方框与四角小花饰、48 点珠环、
  24 片大花瓣、16 片中层花瓣、12 片金/乳白花瓣、8 片内花瓣与中心花芯，
  金/乳白/青/珊瑚/紫/蓝配色
- 许可：**MIT**（原创）；生成日期：2026-12-04

### koi-pond — 锦鲤池塘 / Koi Pond

- 包内文件：`app/src/main/assets/gallery/koi-pond.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("koi-pond")`，序号 7；
  锦鲤经旋转图层绘制）
- 画面：俯视青绿色池水、水下卵石、五组同心涟漪、五条姿态/配色各异的
  锦鲤（白身配红/橙/黑斑、尾鳍胸鳍与眼睛）、六片带缺口与叶脉的睡莲、
  三朵粉色莲花与花苞
- 许可：**MIT**（原创）；生成日期：2026-12-04

### balloons — 热气球田野 / Balloon Fields

- 包内文件：`app/src/main/assets/gallery/balloons.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("balloons")`，序号 8；
  气球条纹经剪影蒙版裁剪）
- 画面：蓝天太阳与云、远丘、三块层叠的拼布农田（作物行）、树篱、红顶农舍、
  蜿蜒小路、四只条纹热气球（红/蓝/绿/橙，带绳索、藤篮与乘客）
- 许可：**MIT**（原创）；生成日期：2026-12-04

### snow-cabin — 雪夜小屋 / Snow Cabin

- 包内文件：`app/src/main/assets/gallery/snow-cabin.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("snow-cabin")`，序号 9）
- 画面：淡蓝雪天与柔日、雪覆远山与雪松、雪地、中央原木小屋（雪顶、
  烟囱炊烟、暖黄发光窗、门与雪堆）、通向门口的脚印、右侧戴帽围巾的雪人、
  雪顶栅栏与全画布飘雪
- 许可：**MIT**（原创）；生成日期：2026-12-04

### color-field — 抽象色场 / Colour Field

- 包内文件：`app/src/main/assets/gallery/color-field.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("color-field")`，序号 10）
- 画面：暖纸底上的抽象色彩场：六块高斯柔边大色场、六块 crisp 圆角色块、
  六个圆环/实心圆、三道大弧线、一条斜向乳白带、12×12 随机色样点阵与细颗粒
- 许可：**MIT**（原创）；生成日期：2026-12-04

### flower-meadow — 繁花野地 / Flower Meadow

- 包内文件：`app/src/main/assets/gallery/flower-meadow.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("flower-meadow")`，序号 11）
- 画面：蓝天白云与太阳、远丘林线与栅栏、三层草地与草叶、150 朵按景深
  缩放的野花（雏菊、罂粟、薰衣草、矢车菊、粉花）、四只蝴蝶
- 许可：**MIT**（原创）；生成日期：2026-12-04

### ginger-cat — 橘猫 / Ginger Cat

- 包内文件：`app/src/main/assets/gallery/ginger-cat.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("ginger-cat")`，序号 12）
- 画面：暖色调房间：左上带窗帘的窗户、右上书架（彩书与盆栽）、墙上小画框、
  木地板与椭圆地毯；中央坐姿橘色虎斑猫（M 形额纹、颊纹、绿眼、粉鼻、
  白胸白爪、胡须、卷尾白尖）；左下红线球与拖线、右下蓝盆绿植
- 许可：**MIT**（原创）；生成日期：2026-12-04

### little-robot — 小机器人 / Little Robot

- 包内文件：`app/src/main/assets/gallery/little-robot.jpg`
- 生成脚本：`tools/gen_puzzle_art.py`（`@scene("little-robot")`，序号 13；
  齿轮由 `_gear` 图元绘制）
- 画面：深蓝工坊：中央圆形舷窗（星空与行星、十字窗棂）、墙面齿轮、
  两侧货架（彩盒）与仪表显示器、透视网格地板；中央友好机器人（金属头身、
  青色发光眼、胸口爱心屏与三色按钮、天线红灯、耳罩、手臂爪手、腿脚）与
  周围火花星点
- 许可：**MIT**（原创）；生成日期：2026-12-04

## 音频素材（9 个文件：8 条 Kenney CC0 OGG + 1 条本项目合成 WAV）

音频目录：`app/src/main/assets/audio/`。复制日期统一为 **2026-12-04**；
8 条 OGG 于当日从本机已核验许可的资产库 `~/Developer/Personal/pico-asset-library/kenney/`
（仓外只读位置；绝对路径不入库）按 WP9 契约逐文件复制，复制后 SHA-256 与
源文件逐一一致，容器头均为 `OggS`（Ogg Vorbis）。Kenney（Kenney Vleugels，
`https://kenney.nl`）的 **Interface Sounds** 与 **Impact Sounds** 资源包均以
**Creative Commons Zero v1.0 Universal (CC0-1.0)** 发布（各包 `License.txt`
原文：`License: (Creative Commons Zero, CC0) http://creativecommons.org/publicdomain/zero/1.0/`；
CC0 不要求署名，Kenney 建议署名 `Assets by Kenney (https://kenney.nl), released under CC0 1.0.`）。
本应用不使用任何第三方游戏/影视音效。

| 包内文件 | 来源包 / 源相对路径（`~/Developer/Personal/pico-asset-library/kenney/` 下） | 触发点（SPEC §6.1） | 基准增益 | 许可 |
| --- | --- | --- | --- | --- |
| `click_001.ogg` | `interface-sounds/Audio/click_001.ogg`（Interface Sounds） | 通用按钮/控件点击 `AudioCue.CLICK` | 0.25 | CC0-1.0 |
| `click_003.ogg` | `interface-sounds/Audio/click_003.ogg`（Interface Sounds） | 暂停 / 重开 `SoundPuzzlePort.pauseRestart` | 0.30 | CC0-1.0 |
| `select_001.ogg` | `interface-sounds/Audio/select_001.ogg`（Interface Sounds） | 抓起碎片 `AudioCue.GRAB` | 0.30 | CC0-1.0 |
| `drop_001.ogg` | `interface-sounds/Audio/drop_001.ogg`（Interface Sounds） | 松手吸附到格（无论对错，同调不惩罚）`AudioCue.SNAP` | 0.40 | CC0-1.0 |
| `confirmation_001.ogg` | `interface-sounds/Audio/confirmation_001.ogg`（Interface Sounds） | 对位锁定叠播第一层 `AudioCue.LOCK` | 0.50 | CC0-1.0 |
| `switch_001.ogg` | `interface-sounds/Audio/switch_001.ogg`（Interface Sounds） | 提示 `AudioCue.HINT` | 0.30 | CC0-1.0 |
| `confirmation_004.ogg` | `interface-sounds/Audio/confirmation_004.ogg`（Interface Sounds） | 错误 / 拒绝 `AudioCue.ERROR` | 0.30 | CC0-1.0 |
| `impactWood_medium_000.ogg` | `impact-sounds/Audio/impactWood_medium_000.ogg`（Impact Sounds） | 对位锁定叠播第二层轻木归位音 `AudioCueMapping.LOCK_WOOD_ASSET` | 0.35 | CC0-1.0 |
| `complete_arpeggio.wav` | 本项目脚本 `tools/gen_puzzle_audio.py` 固定种子 `SEED=20261204` 合成（标准库 `wave`+`math`+`random`，44.1 kHz / 16-bit / 单声道 / 1.200 s，C5-E5-G5-C6-E6 五音上行琶音） | 全部锁定完成 `AudioCue.COMPLETE` | 0.60 | **MIT**（原创，Copyright (c) 2026 Boulea7） |

复现命令（仅 Python 标准库，隔离模式）：

```sh
python3 -I tools/gen_puzzle_audio.py
# 输出 app/src/main/assets/audio/complete_arpeggio.wav；同种子两次运行 SHA-256 一致。
```

台账与包内文件的一一对应、`OggS`/`RIFF....WAVE` 头与 WAV 格式由
`app/src/test/kotlin/io/github/boulea7/spatialpuzzle/audio/AssetLedgerTest.kt`
在 `./gradlew --offline testDebugUnitTest` 中强制校验；映射与增益由
`AudioCueMappingTest` 钉死。SoundPool `maxStreams=12`、
`USAGE_ASSISTANCE_SONIFICATION`，加载/播放全部失败静默降级，不申请音频权限。

## 台账维护规则

1. 新增内置图片或音频必须先确认许可（CC0-1.0 / 原创 MIT / 其他宽松许可），并在本文件
   逐文件登记 id、标题、来源 URL、许可、复制日期与修改说明。
2. `gallery.json` 的 14 条记录与 `app/src/main/assets/gallery/` 文件、本台账三者
   必须一一对应；`GalleryManifestTest` 与 `python3 -I tools/build_gallery.py --check`
   会强制校验。
3. 不引入平台许可（如 Pexels/Unsplash 平台许可）照片作为随包再分发素材；
   真实照片需求由用户本地导入通道覆盖（图片只存应用私有目录，不上传）。
4. `app/src/main/assets/audio/` 的每个音频文件必须在本文件「音频素材」表登记，
   且表中出现的每个音频文件名都必须有包内文件；`AssetLedgerTest` 强制一一对应
   并断言 OGG/WAV 容器头。新增 Kenney 音效仍取 `~/Developer/Personal/pico-asset-library/kenney/`
   已核验 CC0 包，复制后核对 SHA-256 与文件头。
