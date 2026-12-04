# SpatialPuzzle 空间拼图 — 产品与建造规格（SPEC）

> 版本：v0.1（2026-12-04）。本文件为完整建造规格，共 17 章：摘要、1 产品定位与对标、2 玩法设计（面板 + MR 房间双模式）、3 图源方案、4 MVP 功能清单（20 项）、5 空间交互与输入映射、6 音效与触觉、7 数据与隐私、8 架构与仓库结构、9 依赖与许可证表、10 性能预算、11 测试计划（状态机 JVM 单测 + 30 分钟模拟）、12 30 分钟 Soak 方案、13 验收标准、14 商店素材与上架、15 风险与对策、16 任务分解表与里程碑、17 参考来源。
> 状态：建造规格候选（W30「更多克隆规格」工作流产物）。代码实现与本文冲突时，先改本文再改代码。
> 选题依据：`docs/clones/RANKING.md` 榜单第 8 名 `spatial-puzzle`（加权 3.85，§2 总表第 45 行、§3.8 第 128–134 行、§4 第三波第 212 行）；调研事实固化于 `docs/research/claude-sweep/pico-store-clones.md`（拼图巡游商店数据第 99 行、品类判断第 205 行）与 W30 薄功能工具集群（42 个 PICO 应用含拼图）结论。任务来源：`docs/handoff/INTENT_GAPS_20261204.md` Q08（第 94–99 行，要求产出 SpatialPuzzle SPEC 并评估与 PhotoSpace 共壳）。
> 目标平台：PICO Space Pro（B3110 / PICO OS 6 / Android 16，SM8850P），PICO Spatial SDK 6.3.4（Kotlin Spatial Compose，Kotlin 2.1.20 / AGP 8.13.2 / Gradle 8.13）。面板模式输入以「系统眼动 hover + 裸手捏合」为主、手柄射线与物理键盘为等价通道；MR 房间模式复用 `examples/tracing-table` 已验证的 `PlaneTrackingManager` + `SpatialView`/`AttachmentPanel` 内核，需要 `com.picovr.permission.SPATIAL_DATA` 运行时权限（仅 MR 模式申请，面板模式零权限）。
> 新建产品仓（提案，建仓需用户授权）：`~/Developer/Personal/spatialpuzzle-xr`；GitHub 拟 `https://github.com/Boulea7/spatialpuzzle-xr`（沿用矩阵 `Boulea7/<slug>-xr` 命名，已存在 `tracespace-xr`、`focusspace-xr` 等同构仓）；包名 `io.github.boulea7.spatialpuzzle`；桌面标签：**空间拼图**（品牌名 SpatialPuzzle）。
> 开源许可：产品代码与 `tools/` 脚本整体 **MIT**；当前 14 张内置场景图全部为本项目 Pillow 脚本原创（MIT），音效为 8 条 Kenney CC0 OGG + 1 条原创 MIT 合成 WAV；PICO Spatial SDK 为专有 EULA 依赖，Gradle 拉取、不随仓再分发二进制。
> 节奏定位：RANKING §4 把 SpatialPuzzle 排在**第三波（2027 Q1 起）**，不占用 2026-12-19 中国区冲刺人力（第一波为 WordSpace/TraceSpace/FocusSpace/Neon Coaster）；本规格按可立即扇出实现的完整建造文档写，建议开工窗口为 12-19 后或与 PhotoSpace 切片并行；参赛主窗口为全球 Devpost 赛区 **2027-02-01 12:00 PT** 截止（官方模拟器 + `pico-cli` 可评审，面板模式保证模拟器可玩）与 Vibe Lab 长期在架（赛程事实见 `docs/CONTESTS_AND_AWARDS.md` 第 15–16 行）。
> 干净室纪律：只依据公开商店数据、公开评论归纳、官方文档与本机已核验的 MIT/CC0 资产做独立实现；不反编译商业 APK，不复制任何对标应用的代码、素材、图标、文案或名称。对标产品名仅出现在第 1 章功能对比与第 17 章来源中；产品自身内容库、代码、资源、文案、商店物料不得出现任何第三方游戏/影视 IP 名称、角色与美术（门禁见第 4 章第 19 项）。
> 占位符约定：发行主体、联系邮箱、隐私政策网址等只有用户知道的信息，全文用 `{{发行主体}}`、`{{联系邮箱}}`、`{{隐私政策网址}}` 占位，提交前由用户替换；本文件不含任何个人姓名、手机号、住址、邮箱、设备序列号、IP 或凭据。

---

## 摘要

SpatialPuzzle 是一款**离线可用、无账号、无数据收集、图片完全由玩家自己决定**的 PICO 空间拼图：玩家从系统相册（Photo Picker/SAF）、分享 Intent 或 GazeDrop 投送目录选一张照片，或从 14 张内置原创场景图中选图，切成 3×3（9 片）、4×4（16 片）、5×5（25 片）网格（可选经典齿边轮廓），在**原生 Spatial Compose 面板**里拖拽/捏合拼合，松手按格位吸附、内容对位才锁定，带计时、步数、提示、撤销、参考图、最佳纪录与续局存档；差异化核心是 **MR 房间模式**——进入彩色透视 Mixed Stage 后，棋盘按检测到的真实**桌面（水平平面）或墙面（垂直平面）**锚定，拼片以世界坐标散落在棋盘周围的真实表面上，玩家用手柄射线（或注视+头部射线的裸手通道、控制条按钮/键盘）把散片抓起、在平面上移动、靠近正确格位时高亮预览、松手吸附，正确拼合给出音效、触觉与归位动画。产品正面解决 RANKING §3.8 记录的轻量拼图差评簇（封面卡死、拼接误合并、需双手旋转、内容少、自定义图被订阅墙锁住），但**不正面复刻**《拼图巡游》（Puzzling Places 官方移植，摄影测量 3D 模型 + 20+ DLC，¥49.9、1520 评 91%，来源 `docs/research/claude-sweep/pico-store-clones.md` 第 99 行）：我们只做原创 2D 图片切分与轻量 MR 散片，核心链路全部由仓内已验证积木构成（Spatial Compose 面板壳、tracing-table 平面跟踪/世界面板内核、pico-asset-library 的 CC0 音效），RANKING 估工作量 S–M 2–4 周、加权 3.85 排第 8。

---

## 1. 产品定位与对标

### 1.1 一句话定位

**「把你自己的照片，散落在房间的桌面或墙上，用手或射线一片片拼回原样」的开源空间拼图。** 面板模式保证任何环境（含 Devpost 官方模拟器、无平面检测的设备）都能完整通关；MR 房间模式是 PICO Space Pro 上的空间原生价值，也是参赛演示的名场面：透视画面里真实桌面/墙面上浮着一张未完成的拼图，散片分布在棋盘四周，抓起一片靠近正确位置时格位亮起、松手「咔」地归位。

设计选择沿用 `docs/SPATIAL_GAME_STUDIES.md` 第 5 行记录的项目设计原则：「**一次动作看得见变化，一局结束留下可带走的内容**」——每次吸附都有位置、声音、触觉与状态的一致反馈；一局完成后留下完成图（可保存到系统相册）、最佳纪录与可复现的种子对局。

### 1.2 需求与对标事实（2026-12-04 调研口径）

下表只归纳公开功能形态、价格与差评主题，不复制对方任何资产；事实来源为 `docs/clones/RANKING.md` §3.8（第 128–134 行）与 `docs/research/claude-sweep/pico-store-clones.md`。

| 对标（仅功能对标） | 价格 / 评分与状态（2026-12-04 口径） | 公开差评 / 弱点要点（评论归纳，不披露昵称） | SpatialPuzzle 的硬性功能对策 |
| --- | --- | --- | --- |
| 拼图巡游（Puzzling Places 官方 PICO 移植，realities.io） | 本体 ¥49.9 + 20+ DLC；中国区 91%、1520 评分；VRDB 聚合 Quest 版 4.8/1510、曾获 DICE 提名（RANKING §3.8）；商店页 `https://store.picoxr.com/cn/detail/1/2870` | 摄影测量 3D 模型 + 持续内容的成熟旗舰；争议在商业模式：多次更新把原免费/已购基础包转为付费 DLC、存档/已购 DLC 丢失、多人黑屏（`pico-store-clones.md` 第 99 行） | **不正面复刻 3D 扫描拼图**；只做 2D 图片切片 + 轻量 MR 散片；核心完全免费开源、无 DLC、无 IAP、无账号；自定义图片是一等公民而非订阅功能 |
| 魔法拼图（PICO 国区免费 Demo） | 免费；189 评、推荐率 99%；仅 2 个模型、15/35 片（RANKING §3.8 第 130 行） | 差评集中：封面卡死、拼接误合并、需双手旋转、内容少 | 状态机逐片判定、**绝不自动合并相邻块**（2.3/2.4）；v1.0 即 14 张内置图 × 3 档难度 + 无限用户图片；**不做旋转**（切片方向固定正立，消除「需双手旋转」痛点）；冷启动 ≤3 s、封面不卡 |
| 梦幻拼图（PICO 国区） | ¥15.9；仅 1 条家长好评（RANKING §3.8 第 130 行） | 供给粗糙、口碑样本极小 | 亲子/家庭场景：大拼片热区、3×3 入门、参考图与提示、完成图可保存；中英双语 |
| Petricore 面板 Puzzle Bundle 移植三款（扫雷/麻将/纸牌，PICO 国区 Space Pro 独占） | 各 ¥17.9、8 语言、**全 0 评分**（RANKING §3.8 第 130 行） | 证明「可与其他应用同时开启」的面板玩法有官方 Panel Bundle 背书，但国区移植供给粗糙、无口碑 | 原生 Spatial Compose 多窗（对局窗 + 图库战绩窗 + 设置 Subwindow + 状态胶囊）；面板可与真实房间及其他应用并存；30 分钟 soak 与真机验收按赛事红线 |
| 手机/平板拼图 App（形态参照，不点名复制） | 免费 + 广告/IAP 海量供给 | 平面 2D、广告打断、自定义图常被锁、无空间交互 | 无广告、无网络、无权限膨胀；MR 房间散片是 2D 屏幕无法实现的价值；用户照片不出头显 |

**功能等价清单（评委可对照逐项验证）**：相册/文件/分享/GazeDrop 四种选图入口、正方形裁剪、14 张原创场景内置图、3×3/4×4/5×5 三档（9/16/25 片）、网格切片与可选齿边、面板拖拽/捏合 + 格位吸附 + 对位锁定、MR 桌面/墙面双锚定散片模式、手柄/裸手视线/键盘三通道等价、参考图开关、提示、撤销、暂停、重开、计时与步数、按图按难度最佳纪录、自动存档续局、完成演出与完成图保存、图库战绩第二窗、中英即时切换、无障碍降级、全离线、30 分钟稳定。

### 1.3 明确不做（v1.0 范围外，参赛/商店版不得留半成品入口）

- 摄影测量 3D 模型拼图、3D 拼块物理（Filament/ECS 网格拼块列 v1.1 技术验证，RANKING §3.8 提到 Filament Apache 二期）；不做《拼图巡游》式地点扫描内容与 DLC 库。
- 拼片旋转/翻转玩法（v1.0 图片方向固定；旋转作为可选难度列 v1.1，且必须提供一键正立与键盘等价操作，避免重蹈「需双手旋转」差评）。
- 账号、云同步、排行榜、多人协作/对战、UGC 内容流、在线图库与广告。
- 摄像头实拍拼图（不申请 CAMERA；用户图片只来自相册/文件/分享/GazeDrop）、麦克风、语音。
- 眼动/手部关节运行时权限与自研关节手势（面板 hover/捏合走系统输入链；MR 裸手 v1.0 用注视+头部射线通道，直接手部拖拽列 v1.1 spike）。
- 6×6（36 片）及以上难度、异形（非网格）拼图、拼图编辑器/自定义齿边。
- 付费内购/素材包；若未来商业化，按 RANKING §4 第 12 条统一原则走「开源核心 + 原创内容包/赞助」，不做 PICO IAP 不可退解锁。

### 1.4 与矩阵其他产品的边界（含 PhotoSpace 共壳评估）

- **与 PhotoSpace（第 4 名，`photospace-xr` 规划中，内核为仓内 MIT `examples/stereo-viewer`）**：RANKING §3.8 与 `docs/handoff/INTENT_GAPS_20261204.md` Q08（第 95 行）要求评估「SpatialPuzzle 与 PhotoSpace 共壳」。**结论：不合并为一个应用，共用图片管线与 SpacePanel 壳的快照/helper。** 理由：① 品类与商店分类不同（游戏 vs 相册/相框工具），演示名场面不同（PhotoSpace=2D 照片转立体 + MR 相框；SpatialPuzzle=散片拼合）；② 两者都吃「选图→解码→EXIF→降采样→缓存」管线，把这部分做成 `image-pipeline` 纯 Kotlin/Android helper 各自 vendoring（与 FocusSpace vendoring 云息呼吸内核、TraceSpace vendoring tracing-table 同一矩阵模式，见 `docs/clones/focusspace-SPEC.md` §5.4）；③ Vibe Lab 一仓一应用、包名首次提交后不可改（`~/Developer/Personal/focusspace-xr/docs/VIBELAB_RULES.md` R4/R6/R11），合并会让两个参赛/在架载体互相绑定；④ 工期上共壳省的是壳代码（已有 vibelab-starter 与 focusspace/tracespace 现成基线），不省拼图状态机与 MR 交互这两个真正的工作量。
- **与 TraceSpace（第 1 名，`~/Developer/Personal/tracespace-xr` 已建仓）**：MR 平面跟踪/世界面板内核直接从 Codex 只读检出的 MIT 示例 `examples/tracing-table`（包 `dev.spacepro.tracing`，`~/Developer/Personal/pico-space-pro-kit/examples/tracing-table/`）vendoring 快照，保留 LICENSE 与文件头来源声明；不修改 Codex 主工作树。
- **与 FocusSpace（第 2 名，`~/Developer/Personal/focusspace-xr` 已建仓）**：复用其 Spatial Compose 壳、双语字符串表模式、`SpatialHapticFeedback`、`vibelab_check.py`/`make_icon.py`/`make_poster.py` 工具链与设置/持久化模式（MIT）；无运行时依赖。
- **与 GazeDrop（`gazedrop-xr`，独立 App）**：只约定两个稳定边界——分享 Intent `image/*` 与 `Downloads/GazeDrop` 落盘目录的 SAF 访问（RANKING §5.4 第 277 行记录其落盘约定）；不做构建依赖。
- **与 WordSpace（`wordspace-xr`，Apache-2.0 在建）**：共用 Spatial Compose 面板规范与 i18n/无障碍模式，仅思路与 helper 复制。

### 1.5 品牌、名称与内容合规

- 产品名 **SpatialPuzzle / 空间拼图** 为 RANKING §5.2（第 264 行）登记的独立名称；不使用「魔法拼图」「梦幻拼图」「拼图巡游」「Puzzling Places」「Cubism」等任何对标产品的中文名、英文名、包名、图标、截图或宣传语；`scripts/check-ip-gate.sh` 对 `app/`、`store/`、仓根物料扫描这些词与第三方影视/游戏 IP 词表，0 命中（本 SPEC 位于 `docs/clones/` 调研规格目录，门禁对 `docs/` 白名单）。
- 内置图库只用本项目原创 MIT 场景或已核 CC0/宽松许可素材（第 3 章，当前 14 张均为原创 MIT）；**竞品云库素材中出现过的第三方动漫/影视角色线稿等疑似未授权 IP 形象绝不能进入素材包**（具体名称与红线记录见 RANKING §5.2 第 263 行）；不使用任何第三方游戏/影视的名称、角色、美术、音效。
- 商店文案用描述性「for PICO Space Pro / 适配 PICO OS 6」，不使用 PICO/Meta 等商标 Logo、不暗示官方背书（RANKING §5.2 第 262 行）；参赛按赛事要求在简介首行加 `【PICO Space Program 参赛作品】`。

---

## 2. 玩法设计

### 2.1 30 秒钩子与核心循环

**评审 3 分钟主路径（面板模式，模拟器可走）**：

```
启动 W1（浅色「拼图桌」语言，默认内置图「日落群山」4×4）
  → 0–5 秒：主面板中央是带半透明底图的 4×4 棋盘，右侧托盘散着 16 块切片
  → 5–15 秒：注视一块碎片高亮，捏合抓起（或手柄射线/键盘 Tab+Enter），拖到棋盘
  → 15–25 秒：靠近正确格位时格位描边亮起，松手「嗒」吸附 + 轻木音 + 短触觉，该块锁定
  → 25–30 秒：连续拼对 3 块，计时 00:42、步数 5、已拼 3/16；点「参考图」可看整图
```

**MR 名场面路径（Space Pro 真机，参赛视频前 15 秒）**：W1 选「星云」内置图 + 4×4 → 点「在房间里拼」→ 首次授予空间数据权限 → 彩色透视中看向桌面，平面检测成功，0.64 m 棋盘锚定在桌面中央、16 块切片以世界坐标散在棋盘四周真实桌面上 → 手柄射线抓起一块，碎片抬升、随射线在桌面滑动，靠近目标格时格位高亮 → 松开归位、音效触觉、锁定 → 镜头拉远可见「真实房间里一张正在成形的拼图」。

**核心循环**：选图（内置/相册/GazeDrop）→ 选难度（9/16/25）→ 切片与散布（种子化）→ 逐块抓取-移动-吸附-对位锁定（反馈闭环）→ 全部锁定 → 完成演出 + 战绩落账 + 保存完成图 → 「再拼一张」（同图换种子/换难度）或「换图」。单局为短局：3×3 约 1–3 分钟、4×4 约 4–10 分钟、5×5 约 8–20 分钟（**时长为按片数与同类品类的估算，待真机/模拟实测**；测试章的 30 分钟模拟用于压状态机而非计时断言）。

### 2.2 拼图规格与切片模型

| 难度 | 网格 | 片数 | 棋盘边长（MR 默认片宽 0.16 m） | 面板棋盘目标尺寸 | 定位 |
| --- | --- | --- | --- | --- | --- |
| 轻松 | 3×3 | 9 | 0.48 m | 约 560 dp | 亲子/首次/模拟器评审 |
| 标准 | 4×4 | 16 | 0.64 m | 约 640 dp | 默认 |
| 挑战 | 5×5 | 25 | 0.80 m | 约 700 dp | 熟练玩家 |

- 片宽 MR 可在设置调 0.12–0.22 m（棋盘 0.36–1.10 m）；面板模式棋盘按窗口宽度约束取正方形，最小 480 dp 保证 5×5 每片 ≥ 80 dp 热区。
- **切片**：选图后统一中心裁剪为正方形（裁剪框可手动调整，输出 2048×2048 源图，运行时按难度生成每片位图：2048/n 像素，3×3 每片约 683 px、5×5 约 410 px，足够头显面板与 MR 0.16 m 片的清晰度）；切片坐标 `PieceId("r,c")` 与目标格一一对应。
- **齿边（v1.0 可选视觉，默认开）**：`JigsawEdgeTable` 用对局种子 `seed`（随机 64 位，可由「换个散法」重roll）经确定性 PRNG（`java.util.Random(seed)` 或自研 xorshift，纯 Kotlin 可测）为每条内部网格边生成齿形方向（tab/blank），相邻两片共享同一边且方向互补；外边界为直边。渲染时每片用 `Path` 按齿形轮廓裁剪位图（齿深 = 片边长 × 0.18，齿宽约片边长 × 0.28，贝塞尔/折线参数固定）。**状态机与吸附只认网格格位，不认齿形几何**——齿边是视觉与命中形状，格位判定保证正确性；方形切片模式（设置「经典方片」）关闭齿形，两种模式共用同一状态机与测试。
- **种子与可复现**：每个对局有 `puzzleId = "<imageId>-<n>-<seed>"`；种子决定托盘顺序、MR 散片位姿与齿边表；同一种子在干净安装打开同一存档应得到相同初始布局（对齐 `docs/SPATIAL_GAME_STUDIES.md` 第 50 行「拿另一份干净安装打开同一份数据，核对是否得到相同轨迹、乐句或构图」的社区交换原则；v1.0 不做挑战码分享，种子写入存档与战绩，列 v1.1 分享码）。

### 2.3 拼图状态机（纯 Kotlin，JVM 测试核心）

状态机位于 `domain/puzzle/`，零 Android 依赖、时钟注入；UI 与 MR 渲染只发 intent、收集 `PuzzleState`。

**对局相位 `Phase`**：`READY`（选图/配置后未开始，棋盘与散片已布局，计时未走）→ `PLAYING` → `PAUSED`（计时冻结、交互禁用或仅查看）→ `COMPLETED`（全部锁定）。`READY` 下首次抓取即自动进入 `PLAYING` 并启动计时。

**单片状态 `PiecePlacement`**：

- `Tray(slot: Int)`：在面板托盘槽位（面板模式初始/未上板）；
- `Board(cellRow: Int, cellCol: Int)`：已吸附到棋盘某格（可能正确也可能错误）；
- `Scatter(pose: ScatterPose)`：MR 房间模式中散在真实平面上的世界位姿（`x,y,z` + 平面法向 + 朝向，米）；面板模式不使用。
- 派生 `locked: Boolean`：`placement is Board && cell == piece.targetCell`。锁定片不可再抓取（UI 不响应命中、MR 射线不高亮）。

**意图 `PuzzleIntent` 与转移规则**（reducer 纯函数 `reduce(state, intent, nowMs)`）：

| 意图 | 前置 | 状态变化与规则 |
| --- | --- | --- |
| `Start` | READY | → PLAYING，记录 `startedAtMs`（时钟） |
| `Grab(pieceId)` | PLAYING 且该片未 locked | 记录 `grabbedPieceId`（瞬时 UI 态，不入持久化）；已计一次「抓取周期」起点 |
| `Drag(pieceId, logicalPos)` | 已 Grab | 更新拖拽中的逻辑坐标（面板 dp/棋盘归一化坐标或 MR 平面米坐标），不改变 placement |
| `Release(pieceId, dropPos)` | 已 Grab | 调 `SnapMath.snap`（2.4）：命中格 → placement=Board(cell)，`moves += 1`，若对位则该片 locked 并产出 `PieceLocked` 事件；未命中棋盘 → 回到原 placement（Tray/Scatter），`moves += 1`；清空 grabbed |
| `KeyboardPlace(pieceId, cell)` | PLAYING | 键盘等价：选中片后方向键移动光标格、Enter 直接以该格走与 Release 相同的吸附/判定路径，`moves += 1` |
| `Hint` | PLAYING | `hintsUsed += 1`；产出 `HintEvent(pieceId, targetCell)`（UI 高亮 3 s），不改 placement |
| `Undo` | PLAYING 且撤销栈非空 | 弹出最近一次「非锁定性 Release」的前序 placement 恢复；**锁定成功的 Release 不入撤销栈**（正确片不可撤回，保护完成判定）；撤销不计 moves 回退？——定义：moves 只增不减（步数是操作量），撤销恢复位置但保留步数，避免刷纪录 |
| `Pause` / `Resume` | PLAYING / PAUSED | 暂停记录 `pausedAtMs`；恢复时把暂停时长从计时中扣除（截止时间戳模型，见 7.3） |
| `Restart(seed?)` | 任意非 COMPLETED | 同图同难度重建布局（可换 seed），相位 READY，清空 moves/hints/计时/撤销栈 |
| `CompleteCheck`（每次 Release 后内部调用） | PLAYING | 全部 N 片 locked → COMPLETED，写 `PuzzleRecord`，产出 `PuzzleCompleted` 事件（演出/音效/落账） |

**不可变量与不变量（测试钉死）**：① 每片恰有一个 targetCell 且 `(targetRow,targetCol)` 覆盖全部 N² 格无重复；② 任意时刻每片有且仅有一个 placement；③ locked 片数单调不减；④ COMPLETED 当且仅当 lockedCount == N；⑤ 同一 `Release` 只改变被释放的那一片——**不存在任何自动把相邻片合并/连锁锁定的路径**（直接针对「拼接误合并」差评）；⑥ 暂停期间 `elapsedMs` 不增长；⑦ 非法意图（PAUSED 下 Grab、COMPLETED 下 Release、抓取已锁定片）被忽略且状态不变。

**布局生成 `PuzzleLayout`（纯函数 + 种子）**：

- 面板托盘：`trayOrder = shuffled(pieceIds, seed)`，槽位按托盘网格排列；
- MR 散片：`scatterPoses(seed, n, boardFrame)` 在棋盘锚定平面上生成 N 个散点位姿——桌面模式分布在棋盘矩形外的环形带（距棋盘边 0.08–0.55 m，按种子抖动），墙面模式分布在棋盘四周同平面矩形带；约束：任意两片中心距 ≥ `pieceMeters * 1.15`（拒绝采样，最多 200 次重试后放宽到 1.05 倍并在测试中记录）、所有点在允许散布半径 1.2 m 内、不与棋盘矩形重叠（留 0.02 m 间隙）；
- 面板模式的拖拽坐标与 MR 的米坐标通过同一套「棋盘归一化坐标 `(u,v) ∈ [0,1]²`」换算，`SnapMath` 只吃归一化坐标与格数，保证两种渲染共用判定。

### 2.4 吸附与判定数学（`SnapMath`，JVM 全覆盖）

```
snapCell(dropU, dropV, n, radiusCells = 0.42f): Cell?
  // 棋盘归一化坐标：格 (r,c) 中心 = ((c+0.5)/n, (r+0.5)/n)
  // 先把落点映射到连续格坐标 gx = dropU*n - 0.5, gy = dropV*n - 0.5
  // 最近格 c = round(gx), r = round(gy)；若 (gx-c)^2+(gy-r)^2 <= radiusCells^2
  //   且 r,c ∈ [0,n-1]（边界格允许向外 radius 的吸附带）→ Cell(r,c)，否则 null
isCorrect(piece, cell) = piece.targetRow == cell.row && piece.targetCol == cell.col
```

- 吸附半径 0.42 格（约格宽的 42%）：松手点在格心附近即对齐，降低眼手/射线精度要求；半径过大（如 ≥0.5）会让相邻格争抢，0.42 留 0.08 间隙。参数集中在 `PuzzleTuning`，真机调参只改常量并回写本文。
- **吸附 ≠ 正确**：任何格都有磁吸动画与「嗒」声（位置对齐反馈）；只有对位才播放锁定音、触觉、金边与 `PieceLocked`。错误吸附的片停在格上、可再次抓取（其视觉显示该切片与底图不连续，玩家可自行发现）；提供「参考图」与「提示」辅助。
- MR 坐标换算：射线与锚定平面求交得到世界点 `P`，用棋盘 frame 的 `right/up/normal` 与中心 `C` 做 `u = dot(P-C, right)/boardWidth + 0.5`、`v = dot(P-C, up)/boardHeight + 0.5`（复用 tracing-table `TraceGeometry`/spatial-measure `Geometry.kt` 的有界射线-平面求交，来源 `~/Developer/Personal/pico-space-pro-kit/examples/tracing-table/app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt`）。
- 拖拽预览：`Drag` 过程中每帧算 `snapCell`，命中则目标格显示高亮描边（正确格用松绿、错误候选格用青蓝，**不仅靠颜色**：正确格额外显示对勾角标与更粗描边）。

### 2.5 模式 A：面板拼图流程（Shared Space 主形态）

1. **S0 启动与首屏**：冷启动建 W1（`DefaultWindowContainer { PuzzleDesk() }`），Controller 在 IO 线程加载设置与存档；首帧渲染默认内置图（图库第一张）4×4 的棋盘底图与托盘布局（布局生成是纯内存计算，不依赖存储）；首次启动显示一行可关闭引导「注视碎片会高亮，捏合或按住拖动，靠近格子会自动吸附」。
2. **S1 选图与难度**：顶部「图库」打开 W2 图库战绩窗（或 W1 内图库 Subwindow？——定为 W2 独立窗，见第 5 章）；W2 网格展示 14 张内置图缩略 + 用户图片（来自私有目录索引）+「从相册选择」「从文件选择」「接收 GazeDrop 图片」三个入口；点图 → 难度分段（3×3/4×4/5×5）→「开始拼图」：若当前有未完成对局，弹确认「开始新拼图？当前进度已自动保存」；选图后进入裁剪框（用户图）或直接用内置正方形图。
3. **S2 拼合主循环**：单一 `PuzzleSurface` Canvas 绘制棋盘（底图 ghost 可开关、格线、目标格高亮）、托盘区与全部碎片（齿边 Path 裁剪位图）；`pointerInput` 命中测试用 `PuzzleLayout.hitTest(x,y)`（纯几何可测）；拖拽中碎片放大到棋盘格尺寸并置顶、其余碎片降透明度；松手走 2.3/2.4；锁定片播放归位弹簧动画（180 ms）与金边脉冲。
4. **S3 辅助操作**：参考图开关（棋盘底图在 0.15/0.35/关闭三档透明度循环或滑块）；提示（高亮一块未锁片与其正确格 3 s，每局不限次但记录 `hintsUsed`，战绩页展示）；撤销（最近一次错误放置）；暂停（覆盖层 + 计时冻结 + 碎片不可拖）；重开（确认卡，可选同种子/换散法）。
5. **S4 完成**：最后一片锁定 → 棋盘上 ghost 底图淡出、完整图以 600 ms 淡入 + 边框光效 + 完成琶音 + 成功触觉；完成卡显示图片名、难度、用时、步数、提示次数、是否新纪录；按钮「保存完成图」（经 MediaStore 存 `Pictures/SpatialPuzzle/`，无需存储权限）、「再拼一张」（同图换种子）、「换张图」（回 W2）；战绩写入 `puzzle-records.json`，W2 同次刷新。
6. **S5 存档与退出**：每次 Release/暂停/配置变化合并 500 ms 落盘当前局；`Application.onStop` 强制落盘；杀进程后 W1 启动可「继续上一局」（存档含 imageId 或用户图私有路径、n、seed、每片 placement、计时累计、moves、hints、撤销栈）。

### 2.6 模式 B：MR 房间拼图（桌面/墙面吸附，碎片散落房间）——差异化核心

**技术形态（全部有仓内已验证先例）**：从 W1 点「在房间里拼」→ 检查并申请 `com.picovr.permission.SPATIAL_DATA`（Manifest 唯一权限，与 `examples/tracing-table/app/src/main/AndroidManifest.xml` 第 9 行一致）→ `navigator.openStage(StageStyle.Mixed, UpperLimbRenderMode.Default)` 打开彩色透视 Mixed Stage（DSL 写法与 `tracespace-SPEC.md` 第 107、173 行记录的 TracingApp 同构：`Stage(id="SpatialPuzzleRoom", immersion=Immersion(0,0,100))`）。Stage 内用一个 `SpatialView` + 若干 `AttachmentPanel` + ECS `Entity/TransformComponent` 摆放世界内容，平面跟踪用 vendored 的 `TraceTracking`（`PlaneTrackingManager.start()/subscribeAnchorUpdate/loadAllAnchors()`、`HMDTrackingProvider` 50 ms 轮询、进程级 provider Mutex、3.5 s 快照超时——见 `~/Developer/Personal/pico-space-pro-kit/examples/tracing-table/app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt`）。

**S0 平面发现与锚定**：

1. 进入 Stage 后启动平面跟踪，HUD 控制条显示「缓慢环顾房间，识别桌面或墙面」与开口准星（复用 `TraceReticle` 绘制）；`PlaneTrackingManager` 上报的 `PlaneAnchor` 带平面类型（水平/垂直）与边界三角形。
2. 收集候选平面：优先选面积 ≥ 0.6 m²（桌面棋盘 4×4 需 0.64 m 边长 + 散片环带，实际要求平面可用区域 ≥ 1.4×1.4 m；墙面同理）的水平平面（`PlaneType` 水平，取高度在 0.6–1.1 m 的桌面/茶几优先）与垂直平面（朝向玩家、中心高度 0.8–1.8 m）。候选以控制条上的「桌面：已识别 2 个」「墙面：已识别 1 个」列出，玩家用射线点选或用控制条按钮切换；**自动选第一个合格平面**作为默认，3.5 s 内无任何平面则 HUD 给「未检测到平面」状态与「返回面板模式」主按钮（不卡死、不黑屏）。
3. 棋盘 frame：在所选平面上取一个中心 `C` 与正交基 `right/up/normal`（水平平面：right/up 沿平面、normal 朝上；垂直墙面：up 取重力方向、normal 朝向玩家），棋盘边长 `boardMeters = n * pieceMeters`（默认片宽 0.16 m）；棋盘 `AttachmentPanel`（id `board`，`panelSize(boardMeters, boardMeters)`）的 Transform 用 `paperTransform` 同款公式：位置沿法线抬 1 mm 防 z-fighting，缩放按面板基准米数换算（`TraceScene.kt` 第 283–290 行已验证）。棋盘面板内容是 `PuzzleBoardCanvas`（底图 ghost + 格线 + 高亮 + 已锁定片的完整图像区域）。
4. 平面健康：订阅 `AnchorUpdate.Event.REMOVED` 与跟踪状态；锚点丢失或头姿数据 stale（沿用内核 300 ms 超时）时进入 `RECOVERING`：碎片与棋盘保持最后世界 Transform、交互暂停、HUD 提示「平面跟踪中断，请看向原桌面/墙面」；5 s 内恢复则继续，超时提供「回到面板模式（进度已保存）」。锚点恢复后按新 anchor 重算 frame 并把逻辑格坐标重新投影（状态机 placement 是逻辑格，世界位姿是派生，重投影不丢局）。

**S1 碎片散落与世界摆放**：

- 每片一个 `AttachmentPanel`（id `piece-<r>-<c>`，尺寸 `panelSize(pieceMeters, pieceMeters)`，透明背景，内容为该切片的齿边/方片 Canvas），初始 Transform 由 `PuzzleLayout.scatterPoses` 的米制位姿 + 同一平面 frame 生成（2.2）；散片面板 `enableSpatialHittestProvider` 按 tracing-table 准星同款方式配置，保证射线命中。
- 抓起反馈：被抓片 Transform 沿平面法线抬升 0.03 m、缩放 1.10，Canvas 绘 hover 金边；锁定片播放 180 ms 归位插值（世界 Transform 动画用 `remember` 时间戳在 `SpatialView.update` 中推进，或用 Compose 动画驱动面板内绘制 + 一次性 Transform 补间——实现时以真机平滑度为准，**待实测**）。
- **面板数量闸门（Day2 spike，最高技术风险）**：4×4 = 16 个碎片面板 + 棋盘 + HUD = 18 个 AttachmentPanel；5×5 = 27 个。需在 Space Pro 真机验证同屏面板数上限、`SpatialView` 更新开销与 90 Hz 帧时间；若 25 片路径不达标，降级顺序：① MR 模式仅开放 3×3/4×4（5×5 只在面板模式）；② 碎片改用 SDK ECS 实体 + 纹理平面（需先核实 6.3.4 core ECS 的网格/材质 API，**待核 API**）；③ MR 模式改为「单一大面板承载房间俯视图」的伪 MR（不满足本规格目标，仅作最后兜底且必须在商店文案如实描述）。spike 结论回写本章。

**S2 MR 抓取-移动-放置（三通道）**：

- **手柄射线（MR 主通道，最稳）**：手柄射线与碎片面板/平面求交（控制器位姿经 Spatial SDK tracking provider 获取，具体 provider 类在 Day1 对照 `examples/controller-tracker-harness` 与 SDK 6.3.4 API 核实，**待核**；若控制器射线由系统面板输入链提供，则对碎片 AttachmentPanel 的 Compose 指针事件取命中坐标）。扳机按下 = `Grab`；移动中每帧把射线与锚定平面的交点经 frame 反算为归一化 `(u,v)` 发 `Drag`；松开 = `Release` 走同一 `SnapMath`。触觉用 `SpatialHapticFeedback`（复制自 focusspace/tracespace 的 MIT helper）。
- **裸手眼手（不申请手部关节权限的 v1.0 路径）**：系统眼动 hover + 捏合命中碎片面板触发 `Grab`；抓起后碎片跟随**头部前向射线**（`HMDTrackingProvider`，TraceTracking 已验证 50 ms 轮询）与平面的交点移动（「视线带片」）；再次捏合/松开触发 `Release`。HUD 明示操作方式「注视碎片捏合抓起，看向目标格，再捏合放下」。裸手直接捏合世界碎片并跟随指尖 3D 位姿的路径列 v1.1（需评估 `com.picovr.permission.HAND_TRACKING` 与 XR Hands/SDK sense 手部 API，参照 `docs/SPATIAL_GAME_STUDIES.md` 第 46 行 PICO 文档区分系统眼手选择与直接使用手部关节数据（附 PICO Unity 手追踪链接））。
- **控制条面板（相机锚定 HUD）**：复用 `TraceStage.bindControls` 的相机锚定 `AnchorEntity(AnchorTarget.createCameraTarget())` + offset `(0,-0.31,-1.35)`、失败回退 Stage 固定坐标（`TraceScene.kt` 第 207–233 行）。HUD 含：当前难度/计时/已拼 n/N、平面切换（桌面/墙面/候选列表）、「下一块」（依次高亮未锁片）、方向 D-pad（移动选中片的目标格光标，等价 `KeyboardPlace`）、「放置」「提示」「撤销」「参考图」开关、「聚拢散片」（把未锁片重新种子散布到棋盘周边，防止散落过远）、「退出房间」（Back/手柄 B/Esc 同处理器，回 W1，局已保存）。HUD 所有按钮 ≥60 dp 热区、走 PICO design 控件。
- **物理键盘**：MR Stage 中蓝牙键盘经 HUD 按钮焦点 + 全局键映射（Tab 切选中片、方向键移格、Enter 放置、H 提示、U 撤销、R 参考图、Esc 退出）；面板模式键盘路径见 5.5 映射表。

**S3 MR 完成**：最后一片锁定后，棋盘面板切换为完整图（与面板模式同一完成演出组件），HUD 显示完成卡与「保存完成图 / 再拼一张 / 回到面板」；Stage 不自动退出，玩家可转头看房间里拼好的整图（这是 MR 模式独有的可传播画面）；录屏/截图只渲染虚拟内容（系统录屏含透视画面属用户行为，我们的分享图导出只用虚拟位图）。

---

## 3. 图源方案

### 3.1 三条用户图片通道（全部本地、无网络）

1. **系统照片选择器（主通道）**：用 AndroidX Photo Picker（`PickVisualMedia`，`ActivityResultContracts.PickVisualMedia`，`ImageOnly`；minSdk 32 走系统 Photo Picker，Android 13+ 原生、低版本由 AndroidX 回退），无需任何存储权限；选中后拿到 `content://` URI，经 `ContentResolver` 读流。
2. **SAF 文件选择与分享接收**：`ACTION_OPEN_DOCUMENT`（`image/*`，可访问 U 盘/文档提供方，`takePersistableUriPermission` 按需）；Manifest 加 `ACTION_SEND`（`image/*`）intent-filter，可从系统相册/文件/其他 App「分享到空间拼图」；这与 tracing-table 的选图通路一致（`docs/clones/tracespace-SPEC.md` 第 93 行记录其 SAF/分享 Intent 设计）。
3. **GazeDrop 投送目录**：GazeDrop（`gazedrop-xr`）的核心场景是照片互传并落盘 `Downloads/GazeDrop`（RANKING §5.4 第 277 行）；SpatialPuzzle 在 W2 图库提供「从 GazeDrop 收件箱导入」，经 SAF `ACTION_OPEN_DOCUMENT_TREE` 或对 `Downloads/GazeDrop` 的 `content://` 访问列出图片；MVP 不做 GazeDrop 协议直连（无网络/无服务依赖），只消费其落盘约定。

**导入即自持**：选中图片在 IO 线程解码、按裁剪结果处理后复制到应用私有目录 `filesDir/spatialpuzzle/images/<imageId>/source.jpg`（最长边 2048、JPEG q90），后续全部读私有副本；用户删除/移动原文件不影响对局；不申请存储全量权限、不写公共目录（完成图保存除外，走 MediaStore）。

### 3.2 选图后处理管线（纯 Kotlin + Android Bitmap，可 JVM 测几何部分）

- **解码降采样**：`BitmapFactory.Options.inJustDecodeBounds` 先量尺寸，按目标 2048 最长边算 `inSampleSize`（2 的幂），避免大图 OOM；5×5 切片每片仅需约 410 px，源图 2048 足够。
- **EXIF 方向**：用 `androidx.exifinterface:exifinterface`（Apache-2.0）读 orientation 并旋转/翻转位图，保证相册竖拍照片方向正确（对标品类常见「图片横过来」问题）。
- **正方形裁剪框**：选图后进入裁剪预览（Compose），默认中心正方形裁剪，可拖动框与双指/滑块缩放（裁剪框几何 `CropGeometry` 为纯函数：把归一化裁剪矩形映射到源像素，JVM 测试覆盖边界 clamp 与长宽比 1:1）；用户也可直接用默认裁剪。
- **切片生成与缓存**：开局时按 n 把源图切成 n² 个 `Bitmap`（齿边模式保留整格位图 + 齿形 Path 裁剪，不预先切齿形透明图）；切片位图缓存到 `filesDir/spatialpuzzle/cache/<puzzleId>/`（可选，进程内 LruCache + 磁盘缓存，重开同局直接用）；完成图由锁定后的完整源图（或棋盘合成）导出 2048×2048 PNG/JPG 到 `MediaStore.Images.Media.EXTERNAL_CONTENT_URI` 的 `Pictures/SpatialPuzzle/`（API 29+ 无需权限，minSdk 32）。
- **内存预算**：同时驻留的切片位图 ≤ 25 张 × 约 410×410 ARGB_8888 ≈ 16 MB（齿边绘制用同尺寸）；源图 2048² ≈ 16 MB；MR 25 个面板各自纹理由系统管理，App 侧不重复持有多份。

### 3.3 内置原创场景图库（v0.1 交付：14 张，随 APK 分发）

**实现修订（2026-12-04，视觉评审后）**：初版 §3.3 计划的「6 张 ambientCG CC0
无缝材质 + 4 张 Kenney CC0 天空盒 + 4 张抽象生成图」已整体替换。原因：无缝纹理
切成 3×3/4×4/5×5 后每片内容近似（红砖/地毯/钢板各片难以区分），不满足拼图
「每片可辨识」的核心可玩性。交付的 14 张全部是仓内提交的 Pillow 脚本
`tools/gen_puzzle_art.py` 以固定种子 `SEED_BASE = 20261204` 确定性绘制的**原创
场景插画（MIT）**，每张画满整个 1536×1536 画布、跨全画布有构图变化；
`tools/build_gallery.py` 归一为 1536×1536 JPEG q85 并生成 `gallery.json`
（id、文件名、标题中英、来源、许可、种子推荐），14 张合计约 2.5 MiB。
id 顺序与固定推荐种子（88213 起）如下，逐图画面描述见 `ASSET_CREDITS.md` 与
`app/src/main/assets/legal/credits.md`：

| # | id | 中文标题 | English | 场景要点 |
| --- | --- | --- | --- | --- |
| 1 | `sunset-mountains` | 日落群山 | Sunset Mountains | 落日辉光、云、飞鸟、雪顶山脊、湖面倒影、松树 |
| 2 | `night-city` | 夜城灯火 | Night City | 星月夜空、三层天际线、密集亮窗、河面倒影 |
| 3 | `ocean-lighthouse` | 海港灯塔 | Lighthouse Bay | 海浪、帆船、岩石岬角、条纹灯塔与光束 |
| 4 | `forest-fox` | 林间狐狸 | Forest Fox | 林地光束、树木框景、坐姿橘狐、蕨类蘑菇 |
| 5 | `desert-cactus` | 沙漠星夜 | Desert Cactus | 新月星空、流星、层叠沙丘、萨瓜罗仙人掌 |
| 6 | `space-planets` | 星际行星 | Planet Voyage | 星云星野、带环行星、红/蓝行星、火箭 |
| 7 | `mandala` | 几何曼陀罗 | Geometric Mandala | 多层旋转对称花瓣、珠环、角饰、中心花芯 |
| 8 | `koi-pond` | 锦鲤池塘 | Koi Pond | 俯视池水、涟漪睡莲、五条配色各异锦鲤 |
| 9 | `balloons` | 热气球田野 | Balloon Fields | 四只条纹热气球、拼布农田、农舍小路 |
| 10 | `snow-cabin` | 雪夜小屋 | Snow Cabin | 雪顶木屋暖窗炊烟、雪人雪松栅栏飘雪 |
| 11 | `color-field` | 抽象色场 | Colour Field | 柔边色块、圆角色块、圆环弧线、斜带点阵 |
| 12 | `flower-meadow` | 繁花野地 | Flower Meadow | 蓝天白云林线栅栏、150 朵景深野花、蝴蝶 |
| 13 | `ginger-cat` | 橘猫 | Ginger Cat | 温馨房间窗与书架、橘色虎斑猫、毛线球盆栽 |
| 14 | `little-robot` | 小机器人 | Little Robot | 工坊舷窗星空、齿轮货架、友好机器人火花 |

台账与一致性由 `python3 -I tools/build_gallery.py --check`、
`python3 -I -m unittest discover -s tools`（含 `test_gallery_catalog.py` 交叉校验
生成器场景 id/顺序、catalog、`gallery.json` 与 `ASSET_CREDITS`）和 Kotlin
`GalleryManifestTest` / `I18nCompletenessTest` 强制。内置图标题用中性描述，
不使用任何 IP 名称；不选 Pexels/Unsplash 平台许可照片入包（用户自有照片通道
已覆盖真实照片需求）。

**初版 CC0 选料方案（已退役，仅留档）**：选料首选来源曾是本机已核许可的
`~/Developer/Personal/pico-asset-library`；计划中的 6 张 ambientCG 2K 材质
（`Bricks051/Bricks059/Bricks060/Carpet012/Fabric004/DiamondPlate008C`，
CC0-1.0，来源 `https://ambientcg.com/`）与 4 张 Kenney Skyboxes Space
（galaxy/nebula/band/day，CC0-1.0，来源
`https://kenney.nl/assets/skyboxes-space`）未进入当前 APK；其来源 URL 与许可
历史保留在 `ASSET_CREDITS.md` 历史说明与 git 历史中。音频仍使用该资产库的
Kenney CC0 OGG（见 §6.1）。图库后续扩展可继续新增原创场景或已核 CC0 素材，
每加一张必须过许可台账、catalog 测试与 IP 门禁。

### 3.4 图源合规红线

不内置、不下载、不抓取任何商业拼图应用的图片、任何第三方游戏/影视/动漫角色美术、来源不明的 AI 图（Neon Coaster 两张无出处 AI 封面被审计标红线的教训，见 `docs/GAME_MATRIX.md` 第 51 行）；用户图片与 GazeDrop 图片只存应用私有目录、不上传、不进入任何分享/统计/遥测；完成图保存到公共相册是用户主动操作。

---

## 4. MVP 功能清单（v1.0，20 项）

> 每项编号即实现任务与测试追踪号，每项给一句验收标准；范围冻结到实现锁定。4.2 节为明确不做（见 1.3），不得留半成品入口。

### 4.1 必须交付

1. **新仓与工程基线**：新建 `spatialpuzzle-xr`（MIT LICENSE、README、`vibelab.yaml`、`tools/vibelab_check.py` 从 focusspace-xr/tracespace-xr 复制），包名 `io.github.boulea7.spatialpuzzle`，Kotlin 2.1.20 + AGP 8.13.2 + Gradle 8.13，JDK 21 本地 / JDK 17 云构建，compileSdk/targetSdk 35、minSdk 32、仅 `arm64-v8a`、16 KB 页对齐、R1001 三层图标；验收：`./gradlew testDebugUnitTest assembleDebug assembleRelease` 全绿，`python3 -I tools/vibelab_check.py` 无 FAIL，Space Pro 可安装/启动/退出/恢复，冷启动到 W1 可交互 ≤ 3 s。
2. **应用级单一控制器**：`PuzzleApplication` 持有进程级 `PuzzleController`（`StateFlow<PuzzleUiState>`），统一管理当前对局状态机、图库索引、战绩仓库、设置、MR Stage 运行时；W1、W2、设置 Subwindow、Augment 胶囊、MR HUD 全部收集同一实例、只发 intent；验收：任一表面操作后其余表面同次重组更新，代码中不存在第二个持有对局状态的 Composable/单例。
3. **拼图状态机与领域模型**：`domain/puzzle/` 纯 Kotlin（`PuzzleEngine` reducer、`PuzzleModels`、`PuzzleLayout`、`SnapMath`、`JigsawEdgeTable`、`PuzzleClock`），覆盖第 2.3 节全部意图与不变量；验收：`PuzzleEngineTest` 用假时钟与固定种子覆盖完整通关、错误吸附再移动、锁定片不可抓、撤销栈语义、暂停计时、非法意图忽略、COMPLETED 当且仅当全锁，全部通过。
4. **切片/齿边/布局生成**：网格规格 3×3/4×4/5×5；确定性种子 PRNG 生成齿边表（相邻边互补、外边界直边）与托盘/散片布局；`CropGeometry` 正方形裁剪纯函数；验收：`PuzzleGeometryTest` 断言片数 N²、targetCell 全覆盖、齿边互补、散片间距与边界约束、同种子布局逐值一致。
5. **吸附判定**：`SnapMath.snapCell` 半径 0.42 格、边界带、对位判定；验收：`SnapMathTest` 覆盖格心命中、半径外 null、相邻格不串、边界格、归一化↔米坐标往返误差 < 1e-6。
6. **计时/步数/提示/撤销**：运行截止时间戳 + 暂停剩余模型（与 FocusSpace 同款）；moves 按 Release/KeyboardPlace 次数；hintsUsed 计数；撤销栈只存非锁定 Release 的前序 placement（上限 50 步）；验收：`PuzzleClockTest` 覆盖暂停冻结、后台大 tick、恢复续算；撤销后位置恢复且锁定片不受影响。
7. **面板对局主界面 W1**：`PuzzleDesk` + 单一 `PuzzleSurface` Canvas（棋盘、ghost 底图三档透明度、格线、高亮、齿边/方片切片位图、托盘、拖拽态）+ 顶栏（品牌、图库、难度分段、语言、设置、「在房间里拼」入口）+ 底部控制条（计时、步数、n/N、参考图、提示、撤销、暂停、重开）；验收：纯鼠标/触屏在桌面构建可走完一局 3×3；真机眼手/手柄/键盘三通道各走完 4×4 一局。
8. **面板拖拽与命中**：`pointerInput` 自定义拖拽（命中测试用 `PuzzleLayout.hitTest`），拖拽中碎片放大置顶、坐标实时转归一化；手势仲裁（单击选中 vs 拖拽）；验收：快速连续拼 16 片无漏抓/重抓、拖拽不丢片、松手判定与状态机一致；`spatial-lint` 热区规则通过。
9. **MR 房间模式 Stage**：`PuzzleRoomStage`（`StageStyle.Mixed`）+ `SpatialView` + 棋盘/碎片/HUD AttachmentPanel；vendored `TraceTracking`（PlaneTrackingManager + HMDTrackingProvider）与 `TraceGeometry` 射线-平面求交；平面候选选择、棋盘锚定（桌面水平/墙面垂直）、散片世界摆放、平面丢失 RECOVERING 与回退；验收：Day2 面板数量 spike 有书面结论；真机在桌面与墙面各完成一局 4×4；无平面环境（或模拟器）给出明确回退且面板模式不受影响。
10. **MR 三通道交互**：手柄射线抓起-移动-放置（主）；裸手注视捏合抓起 + 头部射线带片 + 再捏合放下（v1.0 不申请手部权限）；HUD 控制条按钮 + 物理键盘等价；验收：三条通道各完成至少 3 片拼合，状态机结果与面板通道完全一致（同一存档可跨模式继续）。
11. **多窗口与生命周期**：W1 对局窗（Manifest `MainPlanarWindow`，默认 1280×860 dp、最小 960×640）+ W2 图库战绩窗（固定 id `puzzle_gallery`，760×880 dp）+ 设置 Subwindow（360 dp Right）+ Augment 胶囊（难度 · mm:ss · n/N）；W2 经 `LocalSpatialNavigator.openWindowContainer("puzzle_gallery",…)` 固定 id 幂等；验收：W1/W2 可同屏可见操作；W2 开关 30 次后 `dumpsys window`/`dumpsys activity activities` 窗口与 Activity 数恒定；Esc/手柄 B 按返回优先级（HUD/确认卡/设置/W2/W1）逐层关闭；Activity `configChanges` 全配置不重建。
12. **图库与选图**：W2 内置 14 张网格（缩略图 + 中英标题 + 各难度最佳标记）、用户图片索引（`images/` 目录扫描 + `gallery-user.json`）、Photo Picker/SAF/SEND/GazeDrop 四入口、裁剪框；验收：飞行模式下选内置图与已导入用户图全流程；导入一张 4000×3000 竖拍 EXIF 照片方向正确、裁剪与切片正常；`image_unreadable` 等错误文案可执行。
13. **音效与触觉**：Kenney CC0 音效接入（`SoundPool`/`MediaPlayer`）：抓起 `select_00x`、吸附 `drop_00x`、正确锁定 `confirmation_00x` + `impactWood_*` 轻木、UI 点击 `click_00x`、完成琶音（Kenney `music-jingles` 选 1 条 CC0 或 `tools/gen_puzzle_audio.py` 合成）；`SpatialHapticFeedback` 短脉冲（抓起 14 ms、吸附 18 ms 复用矩阵预设，锁定/完成参数按 5.2 拟定并真机核对）；设置可关音效/触觉与音量；验收：连拼 25 片声音不丢拍不爆音、SoundPool 流不耗尽；音频文件与 `ASSET_CREDITS.md` 一一对应。
14. **完成演出与战绩**：完成检测 → 完整图淡入 + 光效 + 音/触觉 + 完成卡（图名、难度、用时、步数、提示数、新纪录标记）；`PuzzleRecordStore` 写 `puzzle-records.json`（按 imageId+gridN 的 bestTimeMs/bestMoves、完成次数、最近对局）；「保存完成图」MediaStore；验收：完成后 W2 战绩同次刷新；最佳纪录口径单测覆盖（时间/步数分别取 min、同值并列）。
15. **存档与续局**：`puzzle-save.json`（schemaVersion、当前局完整状态、图片引用、计时累计、撤销栈、种子）原子写（tmp+fsync+rename+`.bak`+corrupt 隔离，模式同 FocusSpace `FocusLogStore`）；设置走 `SharedPreferences("spatialpuzzle_settings")`；验收：`PuzzleSaveStoreTest` 往返/损坏恢复；`am force-stop` 后重启「继续上一局」状态一致（片位、计时、moves、锁定数）。
16. **中英双语即时切换**：`PuzzleStrings` 双语数据类 + `PuzzleI18n` StateFlow；`res/values/strings.xml` 中文默认、`values-en/strings.xml` 仅 `app_name`；切换不重建 Activity/Stage；验收：`I18nCompletenessTest`（zh/en 键集合一致 + main 源码无遗漏中文字面量扫描）通过；真机切换全 UI 即时变语言且杀进程保留。
17. **无障碍与视觉门禁**：`PuzzleTokens` 集中色板（见 5.1）；可点元素 ≥ 60 dp、间距 ≥ 16 dp、破坏性操作间距 ≥ 24 dp；设置提供实底高对比、大字号两档、减少动效、触觉/音效开关；所有碎片/按钮有 `contentDescription`/`semantics`（碎片描述含「第 r 行第 c 列目标，当前位置…」）；验收：`node tools/spatial-lint/cli.mjs --strict` 0 error；grep 门禁无 emoji 图标、无 `#000` 实色描边；大字号下完成卡与控制条不截断；文字对比 ≥ 4.5:1 色值审查 + 真机目检。
18. **离线与权限最小化**：面板模式 Manifest 零 `uses-permission`；MR 模式仅 `com.picovr.permission.SPATIAL_DATA`（运行时申请、拒绝可回退面板）；不声明 `INTERNET`、CAMERA、RECORD_AUDIO、存储全量、POST_NOTIFICATIONS、EYE_TRACKING、HAND_TRACKING；`android:allowBackup="false"`；验收：CI grep 门禁确认 main 源码无网络库/分析 SDK；飞行模式完成面板全流程；`dumpsys package` 权限列表与第 7.4 节一致。
19. **测试与静态门禁**：`testDebugUnitTest` 覆盖第 3–6、14、15、16 项全部纯逻辑与 11.2 的 30 分钟模拟；`assembleDebug/Release/AndroidTest` 通过；产品仓自带 `scripts/check-ip-gate.sh`、`scripts/zero-leak-audit.sh`、`scripts/verify-licenses.sh`；GitHub Actions（JDK 21）跑单测 + spatial-lint + 三门禁；验收：干净克隆全绿，输出存档进 README/soak 报告。
20. **30 分钟 soak 与交付包**：按第 12 章在 Space Pro 完成 ≥1 轮 1800 s 脚本化 + 真人循环（面板 3 局 + MR 2 局 + W2 开关 30 次 + 选图/语言/无障碍切换 + force-stop 恢复），留 0 崩溃/ANR、内存稳态、句柄不泄漏、窗口数恒定、热无 throttling 的报告；参赛/商店物料按第 14 章齐备；验收：报告与物料对照第 13 章验收清单逐项合格；adb/安装/佩戴/提交由用户本人执行（Agent 不运行 adb、不 commit、不 push）。

---

## 5. 空间交互设计

### 5.1 视觉语言与表面清单

品牌色板 `PuzzleTokens`（Day3 真机对比度走查后冻结）：**「木桌拼图」**语言——暖纸白面板底 `#F7F2E7`（浅色默认，与 FocusSpace 深靛、TraceSpace 墨绿宣纸区分），棋盘底 `#EFE6D2`；主色拼图蓝 `#2F6FED`（选中/主 CTA）；吸附正确松绿 `#2E9E6B`；错误候选青蓝 `#38BDF8`；提示暖橙 `#E8833A`；完成金 `#E0A93B`；文字深棕墨 `#2B2620`（对比 ≥ 12:1）。提供深色/实底高对比开关（深棕 `#211C16` + 暖纸文字）。碎片齿边阴影用半透明棕 `#00000022`，不用纯黑描边；所有图标用自绘 VectorDrawable/Canvas 或 PICO 内置 `PicoIcons`，不引入图标包（MVP）。

| 表面 | 形态 / id | 尺寸 / 位置 | 角色 |
| --- | --- | --- | --- |
| **W1 对局台** | 主 Planar `WindowContainer`，Manifest meta `MainPlanarWindow`，`Form.Planar`，`materialbackground=1` | 默认 1280×860 dp，最小 960×640；首开距人 1.5–2 m | 棋盘 + 托盘 + 全部对局控制；应用入口 |
| **W2 图库战绩窗** | 独立 `WindowContainer(id="puzzle_gallery")`，`resizeType=Automatic`，`WindowContainerSize(760.dp, 880.dp, 0.dp)` | Shared Space 可拖到 W1 侧；稳定 id 单例 | 内置/用户图库、选图入口、每图每难度最佳、最近对局、完成统计 |
| **设置 Subwindow** | 原生 `Subwindow(SubwindowPlacement.Right, 360.dp)` | 贴 W1 右侧 | 语言、色板/高对比/字号、减动效、音效/触觉与音量、齿边开关、MR 片宽、关于/许可/隐私入口 |
| **Augment 胶囊** | `window.Augment`（Bottom 锚点） | 视野下方玻璃胶囊 | 难度 + `mm:ss` + `已拼 n/N` + 暂停状态 |
| **S1 MR 房间舞台** | `Stage(id="SpatialPuzzleRoom", immersion=Immersion(0,0,100))`，`StageStyle.Mixed` | 彩色透视全屏；棋盘/碎片为世界锚定 AttachmentPanel（片宽 0.12–0.22 m）；HUD 相机锚定面板（offset `(0,-0.31,-1.35)` m） | MR 散片拼合核心体验 |

### 5.2 输入总原则

- 面板内所有按钮/分段/滑块/开关用 `com.pico.spatial.ui.design` 控件，自动接系统眼动 hover + 捏合/扳机与触觉配置；`PuzzleSurface` 的碎片拖拽是唯一自定义指针交互，走 Compose 面板指针事件（不读手部关节）。
- 视线扫过控件零震动、零音效；触觉只在抓起、吸附、锁定、完成时触发（抓起/吸附直接复用矩阵 `SpatialHapticFeedback` 已验证预设 `confirmSelection()` 32/220 Hz/14 ms 与 `commitPinch()` 45/180 Hz/18 ms；锁定拟用通用 `pulse(60,160,22)`、完成双脉冲，属本产品拟定参数，Day9 真机核对强度后回写）。
- 三条通道对每个主流程等价；无手柄/无键盘时眼手面板路径完整；MR 裸手 v1.0 用注视+头部射线通道，手柄为 MR 主通道，控制条按钮保证无射线精度时可操作。
- 不申请 `EYE_TRACKING`/`HAND_TRACKING` 运行时权限；MR 仅申请 `com.picovr.permission.SPATIAL_DATA`（平面/头姿），且拒绝后面板模式全功能可用。

### 5.3 面板模式交互细则

1. **hover 与选中**：注视/射线指向碎片时碎片轻微上浮（`spatialHoverEffect` + Canvas 描边），`semantics` 描述「拼图块，第 r 行第 c 列，未拼好」；托盘碎片在槽位内显示完整切片缩略（齿边裁剪）。
2. **拖拽**：捏合/扳机按住碎片后进入拖拽：碎片以指针为中心放大到棋盘格尺寸（托盘片原约 110 dp，抓起后约等于棋盘格 ~120–160 dp），`Drag` 坐标经 Canvas 尺寸→归一化换算；拖拽期间目标格实时高亮（2.4）；松手即 `Release`；拖拽取消（指针移出/系统中断）按原 placement 放回，不计 moves？——定义：只有完成一次 Grab→Release 且发生位置变化才计 moves；纯点击选中不计数（实现上 Release 时若 dropPos 与抓取起点逻辑距离 < 阈值且 placement 未变，不计步）。
3. **键盘等价**：`Tab` 在控件间移动；棋盘聚焦后 `←/↑/→/↓` 在碎片/格位间移动选中光标（焦点环），`Enter/Space` 抓起/放下（两阶段：第一次选中抓起、方向键移动、第二次 Enter 放置）；`H` 提示、`U` 撤销、`P`/`Space`（无聚焦碎片时）暂停、`R` 重开、`G` 开图库窗、`Esc` 返回优先级。
4. **窗口缩放**：移动/缩放走系统标题栏与缩放柄；应用声明最小尺寸约束；`PuzzleSurface` 用 `BoxWithConstraints` 按可用边长重算棋盘与托盘布局，任意允许尺寸下棋盘与底部控制条可达（`weight` + 滚动兜底）。

### 5.4 MR 模式交互细则与舒适安全

- **空间范围约束**：所有 MR 内容生成在所选平面中心 1.2 m 半径内；桌面模式要求玩家坐姿时桌面在身前 0.4–1.0 m；墙面模式棋盘中心高度 0.8–1.8 m、距离 1.0–2.5 m；不引导玩家走动或弯腰（散片环带在同一平面内，桌面模式最远片距棋盘边 0.55 m，仍在桌面可达范围；若检测平面边界不足，`scatterPoses` 自动收紧环带）。
- **防晕与舒适**：无自动相机运动、无镜头动画；归位动画是物体局部 180 ms 插值而非相机移动；提供「减少动效」（归位改 80 ms 线性、光效降级）；MR 亮度/透视由系统控制，App 不调 VST 曝光；单次 MR 会话建议 ≤ 15 分钟，HUD 不做强制休息弹窗（v1.1 可加 15 分钟提醒）。
- **误操作防护**：MR 中射线指向已锁定片不高亮、不可抓；「退出房间」与「重开」走 HUD 确认；平面丢失时所有交互冻结但状态保留；「聚拢散片」只移动未锁片且需一次确认（避免把玩家已摆好的错误吸附片？——聚拢只影响 `Scatter` 状态片，已 Board 的片不动）。
- **多表面关系**：进入 Mixed Stage 后 W1/W2 可能被系统暂存（`tracespace-SPEC.md` 第 177 行已记录此行为待真机确认）；MR 高频操作全部在 Stage HUD 内提供，不依赖 W1/W2 同屏；退出 Stage 回 W1 时状态同单例刷新。

### 5.5 输入等价映射表

| 操作 | 裸手眼手（面板） | 手柄 | 物理键盘 | MR 裸手（v1.0） |
| --- | --- | --- | --- | --- |
| 按钮/分段/滑块/窗口 | 注视 hover + 捏合 | 射线 + 扳机 | Tab + Enter/Space | HUD 按钮注视捏合 |
| 抓取/移动/放置碎片 | 捏合按住拖拽 | 射线按住拖拽 | 选中后方向键 + Enter 两阶段 | 注视捏合抓起 → 头部射线带片 → 再捏合放下 |
| 格位吸附预览 | 拖拽中自动 | 拖拽中自动 | 光标格高亮 | 射线/头射线落点格高亮 |
| 提示 | 「提示」按钮 | 按钮 | `H` | HUD「提示」 |
| 撤销 | 「撤销」按钮 | 按钮 | `U` | HUD「撤销」 |
| 暂停/继续 | 底部按钮 | 按钮 | `P` / `Space`（主控制聚焦） | HUD 暂停（回 W1 亦可） |
| 参考图 | 开关/滑块 | 同 | `R` 切换 | HUD 开关 |
| 图库/选图 | W2 按钮 | 按钮 | `G` 开 W2 | 退出 Stage 后在 W1/W2 |
| 退出/返回 | 系统返回手势 | B | `Esc`（返回优先级） | HUD「退出房间」/ B / Esc |
| 语言切换 | 顶栏「中/EN」 | 按钮 | Tab 到按钮 Enter | 设置 Subwindow（W1） |

### 5.6 文案与错误状态原则

所有提示为完整中文句子 + 可执行下一步，双语键表覆盖，典型键：`app_name`（空间拼图/SpatialPuzzle）、`difficulty_easy/normal/hard`（轻松 3×3/标准 4×4/挑战 5×5）、`hint_used`（提示：高亮的两块是一对）、`snap_locked`（拼对了）、`complete_title`（拼图完成）、`save_image_ok`（完成图已保存到相册 Pictures/SpatialPuzzle）、`image_unreadable`（这张图片无法读取，请重新选择）、`picker_unavailable`（系统选择器未能打开，可从相册分享一张图片）、`gazedrop_empty`（GazeDrop 收件箱里还没有图片，用 GazeDrop 投一张试试）、`perm_spatial_needed`（需要空间数据权限来识别桌面/墙面；也可以先用面板模式）、`plane_waiting`（缓慢环顾，让头显识别桌面或墙面）、`plane_none`（没找到足够大的平面，请换一张桌子或墙面，或返回面板模式）、`plane_lost`（平面跟踪中断，请看向原来的桌面/墙面）、`save_corrupt`（存档损坏，已从备份恢复/已开新局）、`confirm_restart`（重新开始？当前进度会被清除，最佳纪录保留）。

---

## 6. 音效与触觉设计

### 6.1 音效资产与触发点（全部 CC0 或自合成，无第三方音乐版权风险）

首选本机 `pico-asset-library/kenney/`（Kenney 包整体 CC0-1.0，包内 `License.txt` 为 CC0 文本，`CATALOG.md` 第 240–242 行登记 Interface Sounds 100 OGG、UI Audio 52 OGG、Impact Sounds 130 OGG）。复制候选文件到 `app/src/main/assets/audio/` 并在 `ASSET_CREDITS.md` 逐条登记；`androidResources.noCompress += .ogg`。

| 触发点 | 候选资产（本次已核对文件存在） | 播放方式 | 设计参数 |
| --- | --- | --- | --- |
| 按钮/控件点击 | `kenney/interface-sounds/Audio/click_001.ogg`（或 `click_002`） | SoundPool | 音量 0.25，与拼图音分通道 |
| 抓起碎片 | `select_001.ogg`（`interface-sounds/Audio/select_001..008.ogg`） | SoundPool | 音量 0.3，短促 |
| 松手吸附到格（无论对错） | `drop_001.ogg`（`drop_001..004.ogg`） | SoundPool | 音量 0.4；错误吸附音调不变（不惩罚） |
| 对位锁定 | `confirmation_001.ogg` + `kenney/impact-sounds/Audio/impactWood_medium_000.ogg` 叠播（纸板/木片归位感） | SoundPool 双流 | 确认音音量 0.5、木音 0.35；锁定节奏与 180 ms 归位动画对齐 |
| 提示 | `switch_001.ogg` | SoundPool | 音量 0.3 |
| 完成 | Kenney `music-jingles` 选 1 条短 jingle（Day5 试听选定并登记）或 `tools/gen_puzzle_audio.py` 合成 5 音上行琶音 WAV（固定种子、MIT） | MediaPlayer/SoundPool | 音量 0.6，完成卡出现时一次 |
| 暂停/重开/错误 | `click_003.ogg` / `confirmation_004.ogg` | SoundPool | 音量 0.3 |

- SoundPool `maxStreams = 12`；快速连拼（5×5 连续锁定）不丢拍、不耗尽流；所有音效受设置「提示音开关 + 音量」控制；音频资产加载失败时静默降级为光效+触觉+状态变化，不崩溃。
- 不做背景音乐循环（拼图是专注类短局，BGM 可选列 v1.1；若加，只取 `audio/` 中已核 CC0 音乐或自合成）；不使用任何商业拼图/游戏的音效。
- 音频焦点：本应用只在前台播放短音效；若系统音频焦点被抢占（来电/系统语音），SoundPool 播放自然中断即可，无需多通道混音；不申请音频权限。

### 6.2 触觉

复用矩阵自有 MIT helper `SpatialHapticFeedback`（从 `~/Developer/Personal/focusspace-xr` 或 `tracespace-xr` 的 `spatial/` 复制，保留版权头），经 `LocalHandControllerHaptic` 发短脉冲；无运行时环境（模拟器/无手柄）try/catch 静默；设置可关；MR 模式手柄扳机与面板捏合的系统自带触觉与自定义脉冲不冲突时以自定义为准（Day9 真机核对强度）。

---

## 7. 数据与隐私（离线优先）

### 7.1 本地文件布局

```
/data/data/io.github.boulea7.spatialpuzzle/files/
├── spatialpuzzle/
│   ├── settings.xml                 # SharedPreferences("spatialpuzzle_settings")
│   ├── puzzle-save.json             # 当前对局（schemaVersion=1，原子写 + .bak + .corrupt-*）
│   ├── puzzle-records.json          # 战绩库（最佳/最近对局，同原子写模式）
│   ├── gallery-user.json            # 用户导入图片索引（id/标题/源 URI 描述/私有路径/导入时间）
│   ├── images/<imageId>/source.jpg   # 导入图自持副本（≤2048，q90）
│   └── cache/<puzzleId>/            # 切片位图磁盘缓存（可随时清除，不进备份）
```

### 7.2 存档 schema（`puzzle-save.json`，schemaVersion=1）

```json
{
  "schemaVersion": 1,
  "updatedAtEpochMs": 1796349600000,
  "puzzleId": "builtin-sunset-mountains-4-seed-88213",
  "image": { "kind": "builtin", "id": "sunset-mountains", "titleZh": "日落群山", "crop": [0.0, 0.0, 1.0, 1.0] },
  "gridN": 4,
  "seed": 88213,
  "phase": "PLAYING",
  "elapsedActiveMs": 245000,
  "pausedAtEpochMs": null,
  "moves": 21,
  "hintsUsed": 2,
  "edgeStyle": "jigsaw",
  "pieces": [
    { "id": "0-0", "targetRow": 0, "targetCol": 0, "placement": { "type": "board", "row": 0, "col": 0 }, "locked": true },
    { "id": "1-2", "targetRow": 1, "targetCol": 2, "placement": { "type": "tray", "slot": 7 }, "locked": false }
  ],
  "undoStack": [ { "pieceId": "2-1", "previous": { "type": "tray", "slot": 3 } } ]
}
```

- MR 散片世界位姿**不持久化**：`ScatterPose` 由 `seed + boardFrame` 派生；续局时若回到面板模式用 tray 布局，回到 MR 时重新检测平面并按种子重布（已 Board/locked 的片按逻辑格恢复，未锁 Scatter 片重新散布）——避免锚点 UUID/世界坐标跨会话失效导致坏档。
- 写入：`.tmp`（flush + `fd.sync()`）→ 旧主文件复制为 `.bak` → rename；读取主文件 → `.bak` → 主备皆坏改名 `.corrupt-<epochMs>` 隔离并开新局，W1 顶部状态条提示 `save_corrupt`，不崩溃。写盘合并 500 ms，`Application.onStop` 强制落盘；单线程 IO Executor，主线程零文件 IO。

### 7.3 计时与战绩口径

- 计时为「活跃时长」：`elapsedActiveMs` 累加 RUNNING 区间；暂停记 `pausedAtEpochMs`，恢复时把 `now - pausedAt` 排除；进程被杀后存档保留 `elapsedActiveMs` 与 phase（若 phase=PLAYING 且无暂停戳，重启后视为 PAUSED 待玩家继续，不把离线时间计入）。
- `puzzle-records.json`：每条 `PuzzleRecord { puzzleId, imageKey(builtin:<id> 或 user:<imageId>), gridN, seed, elapsedMs, moves, hintsUsed, completedAtEpochMs }`；聚合 `bestByKey[imageKey+gridN] = { bestTimeMs, bestMoves }`（时间与步数分别取 min；完成局数 `completedCount`）；W2 展示每图每难度最佳时间/步数、完成局数、最近 20 条。
- 设置键（SharedPreferences，均有默认）：`locale`（zh-CN 默认/en-US）、`theme`（light 默认/dark/highContrast）、`textScale`（1.0/1.15/1.3）、`reduceMotion`(false)、`hapticsEnabled`(true)、`soundEnabled`(true)、`soundVolume`(0.5)、`edgeStyle`（jigsaw 默认/square）、`ghostOpacity`（0.25，三档 0.15/0.25/0.35 + 关）、`mrPieceMeters`（0.16，0.12–0.22）、`mrScatterRadius`（1.2）、`lastImageId`、`lastGridN`（4）。
- 设置内「清除全部数据」（确认卡 + 24 dp 破坏性间距）：删除 `spatialpuzzle/` 下存档/战绩/图片索引与导入图（保留设置），不使用 `rm -rf`（应用内用 `File.delete()` 逐文件删除）。

### 7.4 权限与设备能力清单

| Manifest 声明 / 能力 | 用途 | 明确不申请 |
| --- | --- | --- |
| 面板模式：无任何 `uses-permission` | Photo Picker/SAF/MediaStore 均为系统授权通路，无需权限 | 不声明 INTERNET、CAMERA、RECORD_AUDIO、READ/WRITE_EXTERNAL_STORAGE、POST_NOTIFICATIONS、VIBRATE（触觉走 SDK）、EYE_TRACKING、HAND_TRACKING |
| `com.picovr.permission.SPATIAL_DATA`（仅 MR 模式运行时申请） | `PlaneTrackingManager` 平面与 `HMDTrackingProvider` 头姿，用于桌面/墙面锚定与射线求交；与 tracing-table Manifest 第 9 行一致 | 不读取相机 VST 帧（透视由系统合成）；拒绝后 MR 入口给说明并回退面板模式 |
| `<uses-feature android:name="android.hardware.vr.headtracking" required="false"/>` | 可在头显运行；普通 Android 设备可装用于构建与面板测试 | 面板业务不依赖头姿 |
| meta `pico.spatial.use_experimental_api=1`、R1001 `icon.3d.list/icon.sdf.list` | Spatial SDK 6.3.4 多窗/Stage DSL 与 PXRC 图标 | — |
| `android:allowBackup="false"`、`configChanges` 全配置、`launchMode=singleTask` | 数据不进云备份；配置变化不重建 | — |

`PRIVACY.md` 用简体中文写、可正常打开，结构对齐 `~/Developer/Personal/focusspace-xr/PRIVACY.md` 与 `tracespace-xr/PRIVACY.md`：核心承诺（无网络/无账号/无收集/图片仅本地/开源可审计）、数据项与用途、权限逐项说明、第三方共享（无；PICO Spatial SDK 与 AndroidX 是平台/基础库）、查询删除途径（应用内清除 + 卸载）、联系邮箱 `{{联系邮箱}}`、隐私政策网址 `{{隐私政策网址}}`、生效日期与版本、发行主体 `{{发行主体}}`；商店隐私问卷口径一致。

---

## 8. 架构与仓库结构

### 8.1 技术栈选型：Kotlin + PICO Spatial SDK 6.3.4 Spatial Compose（选定）

| 维度 | Kotlin Spatial Compose 6.3.4（选定） | Unity | WebXR/WebSpatial |
| --- | --- | --- | --- |
| 面板拼图 | Compose Canvas + 指针拖拽是成熟 2D 游戏板模式；矩阵 focusspace/tracespace/wordspace 已验证壳、多窗、i18n、持久化、lint、Vibe 云构建 | Unity 做 2D 切片拼图过重；仓内 `examples/unity-spatial` 仅 5 个骨架文件（`docs/GAME_MATRIX.md` 第 207 行），路线成熟度最低 | Canvas/DOM 拼图可行，但多窗与 PICO 平面/Stage 能力不对等，且团队无 WebSpatial 产品仓基线 |
| MR 房间模式 | `SpatialView`+`AttachmentPanel`+ECS+`PlaneTrackingManager` 在 tracing-table 有 1341 行 MIT 参考实现与 JVM 几何测试，可直接 vendoring | PICO Unity SDK Spatial 可做但需另起工程与团队经验 | WebXR hit-test/anchors 有公开样例（`https://immersive-web.github.io/webxr-samples/hit-test-anchors.html`），但 PICO OS 6 上平面链路与 25 面板性能未验证 |
| 赛事与分发 | Vibe Lab `android_spatial` 云打包有多仓实证；可投中国区 PICO Spatial Kotlin 赛道（最佳应用单组 ¥60,000，`docs/CONTESTS_AND_AWARDS.md` 第 30 行）与 Devpost Android Track | 可投 Unity 赛道 | WebXR/混合壳能否投中国区赛道仍待官方书面口径（`docs/GAME_MATRIX.md` 第 137 行） |
| 许可 | 依赖面全宽松 + PICO 专有 SDK 不入库二进制 | Unity 许可与 PICO Unity SDK 条款另核 | npm 供应链审计面更大 |

结论：**主仓原生 Kotlin Spatial Compose**；不引入游戏引擎、不引入 Room/DataStore（JSON + SharedPreferences 足够）、不引入 Coil（图片加载用自写 Bitmap 解码 + 内存缓存，避免图片库与切片管线重复）、不引入网络库。

### 8.2 仓库与包结构（新建 `spatialpuzzle-xr`，以 focusspace-xr/tracespace-xr 壳为基线）

```
spatialpuzzle-xr/
├── LICENSE                         # MIT（Copyright (c) 2026 {{发行主体}}/Boulea7，建仓时按用户身份定）
├── THIRD_PARTY_NOTICES.md          # tracing-table MIT 内核版权、AndroidX/Kotlin/JUnit、PICO SDK EULA、原创 MIT 图与 CC0/MIT 音
├── ASSET_CREDITS.md                # 14 张内置图 + 音效逐条台账
├── README.md / PRIVACY.md / vibelab.yaml
├── build.gradle.kts / settings.gradle.kts / gradle/wrapper (8.13) / gradle/libs.versions.toml
├── tools/
│   ├── vibelab_check.py + vibelab_rules.json + test_vibelab_check.py   # 复制自 focusspace-xr
│   ├── build_gallery.py            # 内置图缩放/裁剪/生成 gallery.json（标准库 + Pillow 可选）
│   ├── gen_puzzle_art.py           # 4 张原创生成图（固定种子）
│   ├── gen_puzzle_audio.py         # 完成琶音等合成 WAV（标准库）
│   └── spatial-lint/               # 复制自 pico-space-pro-kit-claude/tools/spatial-lint
├── scripts/ check-ip-gate.sh / zero-leak-audit.sh / verify-licenses.sh
├── store/                          # R1001 三层图标、1024 图标、2560×1440 海报、详情图、视频
└── app/src/main/
    ├── AndroidManifest.xml         # MainPlanarWindow 1280×860；puzzle_gallery 容器；Stage；SPATIAL_DATA；SEND image/*；R1001；experimental=1
    ├── assets/gallery/             # 14 张 1536 JPG + gallery.json
    ├── assets/audio/               # Kenney CC0 ogg 候选 + 合成 wav
    ├── res/ (values/strings.xml 中文默认, values-en/strings.xml 仅 app_name, drawable 自绘矢量, mipmap R1001)
    └── kotlin/io/github/boulea7/spatialpuzzle/
        ├── PuzzleApplication.kt
        ├── platform/ (PuzzleActivity.kt, SettingsPrefs.kt, MediaStoreSaver.kt, PhotoPickerContract)
        ├── app/ (PuzzleController.kt, PuzzleUiState.kt)
        ├── domain/puzzle/ (PuzzleModels.kt, PuzzleEngine.kt, PuzzleIntent.kt, PuzzleLayout.kt,
        │                    SnapMath.kt, JigsawEdgeTable.kt, PuzzleClock.kt, PuzzleTuning.kt)
        ├── domain/records/ (PuzzleRecord.kt, BestStats.kt)
        ├── data/ (PuzzleSaveStore.kt, PuzzleRecordsStore.kt, PuzzleCodec.kt, GalleryIndex.kt,
        │          ImagePipeline.kt, CropGeometry.kt, SliceCache.kt)
        ├── mr/ (PuzzleRoomStage.kt, PuzzleRoomRuntime.kt, RoomPanels.kt,
        │        vendored/tracing/ (TraceTracking.kt, TraceGeometry.kt, TraceReticle.kt 快照))
        ├── audio/ (PuzzleSoundPlayer.kt)
        ├── spatial/ (SpatialHapticFeedback.kt)   # 复制自矩阵 MIT helper
        ├── i18n/ (PuzzleStrings.kt, PuzzleI18n.kt)
        ├── tokens/ (PuzzleTokens.kt)
        └── ui/ (PuzzleDesk.kt, PuzzleSurface.kt, PuzzleBoardCanvas.kt, PiecePainter.kt,
                 TrayArea.kt, ControlBar.kt, CropScreen.kt, GalleryWindow.kt, GalleryGrid.kt,
                 RecordsView.kt, SettingsSubwindow.kt, CompleteCard.kt, ConfirmDialogs.kt,
                 MrHudPanel.kt)
    ├── test/kotlin/...              # JVM 单测 + 30 分钟模拟（第 11 章）
    └── androidTest/kotlin/...       # Manifest/资产/存储仪器测试
```

构建基线与 focusspace-xr `gradle/libs.versions.toml` 对齐（2026-12-04 已存在该仓并可读取）：AGP 8.13.2、Kotlin 2.1.20、core-ktx 1.13.0、appcompat 1.6.1、annotation 1.7.0、**PICO Spatial BOM 6.3.4**、junit 4.13.2、org.json 20240303（test）；新增 `androidx.exifinterface:exifinterface:1.3.7`（Apache-2.0，Day1 核验 POM）；Photo Picker 用 AndroidX activity 自带契约（`activity-ktx` 随 appcompat 传递，版本锁定 Day1 `dependencies` 记录）。

### 8.3 分层、线程与渲染

- 依赖方向 `platform → ui → app(controller) → domain/data`；`domain/puzzle` 与 `domain/records` 纯 Kotlin（不 import Android，仅 `java.time`/`kotlin.math`），时钟与随机源注入，JVM 可测；`data/ImagePipeline` 的 Bitmap 部分在 Android 层，裁剪几何在 `CropGeometry` 纯函数。
- 线程：应用级单主线程 Handler 驱动计时 tick（250 ms 刷新计时显示；状态机时间用时间戳，tick 只驱动重绘）；图片解码/切片/JSON 走单线程 IO Executor；`SoundPool` 异步；MR 跟踪协程在 Stage 生命周期内启动/取消（沿用 TraceTracking 的 `Cancellable` 与 Mutex 模式）。
- 渲染：面板模式全部 Compose Canvas 2D（位图切片 + Path 齿边裁剪 + 高亮/动画）；MR 模式为 SpatialView ECS 面板实体 + 面板内 Canvas；无 OpenGL/自研 shader；动画用时间戳驱动、事件重启不排队；`reduceMotion` 降级。
- 资源生命周期：Stage `DisposableEffect` 中 `PuzzleRoomRuntime.close()` 拆实体、停 PlaneTracking、取消跟踪协程、释放面板引用（照 `TraceStage.close()` 第 252–273 行）；Bitmap 切片在对局切换时 recycle/缓存淘汰；SoundPool 在 Application 生命周期创建。

### 8.4 MR 内核 vendoring 清单与漂移控制

从 `~/Developer/Personal/pico-space-pro-kit/examples/tracing-table/app/src/main/kotlin/dev/spacepro/tracing/` 复制冻结快照到 `mr/vendored/tracing/`：`TraceTracking.kt`（平面/头姿跟踪）、`TraceGeometry.kt`（射线-平面几何）、`TraceReticle.kt`（准星绘制，可改用拼图高亮）；`TraceScene.kt` 的 Stage/SpatialView/AttachmentPanel/ECS 摆放模式**参考重写**为 `PuzzleRoomStage`（碎片面板数量与交互不同，不直接复制其 3 面板结构）。每个复制文件加 `// SPATIALPUZZLE-VENDOR: from pico-space-pro-kit/examples/tracing-table @ <commit-sha> (MIT, dev.spacepro.tracing); package relocated; ...` 头；记录来源 commit SHA；`THIRD_PARTY_NOTICES.md` 附 MIT 全文与 kit 仓 LICENSE（`~/Developer/Personal/pico-space-pro-kit-claude/LICENSE` 为 MIT, Copyright (c) 2026 Boulea7）；其 JVM 几何测试复制到 `app/src/test` 随仓跑绿。不复制 `TraceControls.kt`/`ReferenceImage.kt`/`TracingApp.kt` 的产品 UI 与标定流程。

---

## 9. 依赖与许可证表

原则与 focusspace-SPEC 第 6 章一致：运行时依赖面与已验证矩阵基线对齐，不新增重型库；所有第三方代码为宽松许可或平台专有 SDK（不随仓分发二进制）；14 张内置图为原创 MIT，音效为 Kenney CC0 加原创 MIT。版本坐标在 Day1 用 `./gradlew :app:dependencies` 与 POM 复核并写入 `THIRD_PARTY_NOTICES.md`。

| 依赖 / 资产 | 锁定版本 | 用途 | 许可证 | 核实来源（2026-12-04） |
| --- | --- | --- | --- | --- |
| `com.pico.spatial:bom` 及 core/foundation/ui.platform/ui.foundation/ui.design/ui.sense/ui.tracking | BOM **6.3.4** | Spatial Compose、WindowContainer/Subwindow/Augment、`SpatialView`/`AttachmentPanel`/ECS、`PlaneTrackingManager`/`HMDTrackingProvider`、PICO design 控件 | **PICO 开发者平台协议专有（Spatial SDK EULA），非 OSI 开源**；从 `https://artifact.bytedance.com/repository/Volcengine` 拉 AAR，本仓不提交 SDK 二进制；README 写明需 PICO 开发者账号 | 版本与仓库坐标见 `~/Developer/Personal/focusspace-xr/gradle/libs.versions.toml`（同矩阵基线）；PICO 开发者协议 `https://developer-cn.picoxr.com/agreement/`；RANKING §5.1 第 252–253 行 |
| Kotlin stdlib / Gradle / Compose 插件 | **2.1.20** | 语言与 Compose | Apache-2.0 | focusspace-SPEC 第 6 章已核验 Maven POM 与 GitHub LICENSE |
| `androidx.core:core-ktx` | **1.13.0** | Kotlin 扩展 | Apache-2.0 | Google Maven POM（focusspace-SPEC 第 6 章核验） |
| `androidx.appcompat:appcompat` / `androidx.annotation:annotation` | **1.6.1 / 1.7.0** | Activity/兼容 | Apache-2.0 | 同上，版本读自 focusspace-xr catalog |
| `androidx.exifinterface:exifinterface` | **1.3.7**（Day1 核 POM） | 相册图 EXIF 方向 | Apache-2.0 | AndroidX 统一 Apache-2.0；`https://dl.google.com/dl/android/maven2/androidx/exifinterface/exifinterface/1.3.7/exifinterface-1.3.7.pom`（Day1 curl 复核） |
| kotlinx-coroutines（Compose/Spatial 传递；MR 跟踪用） | 解析锁定 | 跟踪协程 | Apache-2.0 | GitHub `Kotlin/kotlinx.coroutines` LICENSE（focusspace-SPEC 已核验） |
| `junit:junit` | **4.13.2**（仅测试） | JVM 单测/模拟 | EPL-1.0（测试依赖不进 APK） | `gh api repos/junit-team/junit4/license`（focusspace-SPEC 已复核） |
| `org.json:json` | **20240303**（仅 test） | 测试 JSON；运行时用 Android 内置 org.json | Public Domain | `https://github.com/stleary/JSON-java/blob/master/LICENSE` |
| Android 平台 API：Bitmap/BitmapFactory/Exif（平台）、MediaStore、Photo Picker、SharedPreferences、SoundPool/MediaPlayer、Vibrator（经 SDK helper）、org.json | API 35（min 32） | 图片管线、存储、音效、触觉 | Android SDK 许可；AOSP Apache-2.0 | 系统提供 |
| 内置图 14 张（6 ambientCG + 4 Kenney skybox + 4 原创生成） | 见 3.3 具体路径 | 内置图库 | **CC0-1.0 ×10；原创 MIT ×4** | `~/Developer/Personal/pico-asset-library/CATALOG.md` 第 17、120、240 行与 §0 许可分布；`ambientcg/LICENSE_NOTES.md` 第 17 行；`kenney/interface-sounds/License.txt` 含「License: (Creative Commons Zero, CC0)」；文件存在性本次 `ls`/`find` 核对 |
| 音效 6–8 条 Kenney OGG + 1 条自合成 WAV | `kenney/interface-sounds`、`kenney/impact-sounds`、`kenney/music-jingles` | UI/抓取/吸附/锁定/完成 | **CC0-1.0**；自合成随产品 MIT | CATALOG 第 240–242 行；本次 `ls` 核对 `click_001..005`、`confirmation_001..004`、`drop_001..004`、`select_001..008`、`switch_001..004`、`impactWood_medium_000..001` 存在 |
| tracing-table 内核快照 3 文件 + 其几何测试 | 复制自 Codex 只读检出 `pico-space-pro-kit/examples/tracing-table`（Day1 记录 commit SHA） | MR 平面/头姿/几何 | **MIT**（kit 仓 LICENSE 为 MIT, Copyright (c) 2026 Boulea7） | 源文件本次读取：`TraceTracking.kt`（295 行）、`TraceScene.kt`（305 行）、`TraceGeometry.kt`（89 行）；`~/Developer/Personal/pico-space-pro-kit-claude/LICENSE` |
| `SpatialHapticFeedback.kt` | 复制自 focusspace-xr/tracespace-xr `spatial/` | 短触觉 | MIT（Copyright (c) 2026 Boulea7） | `~/Developer/Personal/focusspace-xr/`（仓已存在，本次列目录确认） |
| `tools/spatial-lint`、`tools/vibelab_check.py` 等 | 复制自 kit 仓与 focusspace-xr | 静态门禁/物料校验 | 随来源 MIT；不进 APK | `~/Developer/Personal/pico-space-pro-kit-claude/tools/spatial-lint/cli.mjs`（存在）；`~/Developer/Personal/focusspace-xr/tools/vibelab_check.py`（存在） |
| UI 图标 | PICO 6.3.4 内置 PicoIcons + 自绘 Vector/Canvas | 全部图标 | PicoIcons 随 SDK EULA；自绘 MIT | focusspace-SPEC 第 6 章同口径；MVP 不引入 Lucide/Phosphor/Material 包 |

**明确不引入（MVP）**：Coil/Glide（自写解码缓存）、Room/KSP/DataStore（JSON+SP 足够）、OkHttp/Retrofit（无网络）、Media3（短音效 SoundPool 足够）、Filament/Unity（MR 用 AttachmentPanel 路线）、任何 GPL/LGPL/AGPL/CC-NC 依赖与素材；`Noice` 等 GPL 项目只参考交互不拷代码（RANKING §5.1 红线表）。

**许可核验动作（Day1 与 Day10 各一次）**：`./gradlew :app:dependencies --configuration debugRuntimeClasspath > build/deps.txt` + `scripts/verify-licenses.sh` 扫 POM 许可；复制文件保留 MIT 头与来源 commit；`ASSET_CREDITS.md` 逐文件核对；`.gitignore` 含 `*.aar`、`build/`、`.gradle/`、`local.properties`、keystore；`scripts/check-ip-gate.sh` 对 `app/`、`store/`、仓根物料扫描对标产品名与 IP 词（`docs/` 白名单）。

---

## 10. 性能预算（90 Hz / 热 / 内存 / 包体 / 启动）

设备基线同 focusspace-SPEC 第 8 章：PICO Space Pro（B3110，SM8850P，16 GB LPDDR5X，双 4K Micro-OLED 90 Hz；Shared Space 活跃多窗 `MemAvailable ~4.25 GB`），数字取自 `~/Developer/Personal/pico-space-pro-kit-claude/docs/SM8850P_OFFLINE_BENCHMARKS.md`（文件本次确认存在）。本应用面板模式为 2D Canvas + 位图，MR 模式为 ≤27 个轻量面板，预算留足余量；MR 面板数量是唯一需要真机闸门的项。

| 维度 | 预算 / 目标 | 测量与门禁 |
| --- | --- | --- |
| 显示帧率 | 面板 W1/W2 交互稳态 App 帧 ≥ 80 fps；拖拽/连拼段 `gfxinfo` 90 百分位帧 ≤ 11.1 ms、Janky < 5%；MR Stage 4×4（18 面板）稳态 ≥ 72 fps（目标 80），5×5 若 spike 不达标按 8.4 降级 | `adb shell dumpsys gfxinfo io.github.boulea7.spatialpuzzle reset` 分段；`spacepro xr soak-test --package io.github.boulea7.spatialpuzzle --duration 1800 --interval 30 --json` |
| 主线程帧成本 | Canvas 每帧绘制（棋盘 + ≤25 片位图 + 高亮动画）App 侧 ≤ 6 ms；拖拽坐标换算与命中为纯函数 O(n)（n≤25）；主线程零文件 IO、零位图解码 | 代码审查 + gfxinfo；Perfetto 抽查拖拽段 |
| 内存 | APK ≤ 55 MB（14 张 1536 JPG 约 6–10 MB + 音效 < 2 MB + 矢量/图标；对照拼图巡游大包与宁静心屿 2.13 GB 反面）；运行 PSS 稳态 ≤ 400 MB（面板）/ ≤ 600 MB（MR 25 面板，目标），红线 800 MB；soak 末 10 分钟均值较第 5–10 分钟增长 < 20% | 每 5 分钟 `dumpsys meminfo` 提取 TOTAL PSS；soak-test JSON 趋势 |
| 位图内存 | 切片位图同时驻留 ≤ 25×(410²×4B) ≈ 17 MB + 源图 16 MB；MR 面板纹理由系统管理，App 不重复持有；切换对局 recycle 旧切片 | 代码审查 + `dumpsys meminfo` Graphics 分项 |
| 热 | 30 分钟循环无 `THERMAL_THROTTLING/SEVERE/CRITICAL`；thermal_zone 温度末 10 分钟趋平；真人无烫感/眩晕主诉 | 每 5 分钟 `dumpsys thermalservice` + `cat /sys/class/thermal/thermal_zone*/temp` |
| 启动 | 冷启动到 W1 可交互 ≤ 3 s；首帧渲染默认棋盘（布局纯内存），存储/图库索引 IO 不阻塞首帧 | `am start -W -n io.github.boulea7.spatialpuzzle/.platform.PuzzleActivity` |
| 存储 | 应用私有数据 ≤ 60 MB（含用户导入图与切片缓存；缓存可清）；14 内置图在 APK 内不计数据 | `du -sh /data/data/io.github.boulea7.spatialpuzzle` |
| 窗口/句柄 | W2 开关 30 次 WindowContainer/Activity 数恒定；MR Stage 反复进出 10 次后 AttachmentPanel/Entity 与 PlaneTracking 协程不泄漏、音频句柄不增长 | `dumpsys window`/`dumpsys activity activities` 检索包名；`ls -l /proc/<pid>/fd` 计数；logcat 过滤 PlaneTracking/SpatialView |
| 包体对齐 | 仅 arm64-v8a；`zipalign -c -P 16`；无自研 `.so`（Spatial 传递 `.so` 则 ELF `p_align ≥ 0x4000`）；R1001 三层 meta 齐备 | `python3 -I tools/vibelab_check.py`；`unzip -l` 核对 |

---

## 11. 测试计划（拼图状态机 JVM 单测 + 30 分钟模拟）

### 11.1 JVM 单元测试（`app/src/test`，`./gradlew testDebugUnitTest`，JDK 21）

纯逻辑层全覆盖；测试类与第 4 章编号一一对应，状态机是重点。

| 测试类 | 覆盖点 |
| --- | --- |
| `PuzzleEngineTest` | 假时钟 + 固定种子：READY 首次 Grab 自动 Start；完整 9/16/25 片按目标格 Release 通关并产出 COMPLETED；错误格吸附后可再 Grab 移动；锁定片 Grab 被忽略；PAUSED 下所有对局意图被忽略；COMPLETED 后 Release 被忽略；非法 PieceId 不改变状态；`moves` 每次有效 Release +1 且撤销不回退；Hint 计数与事件；Undo 恢复前序 placement 且锁定 Release 不入栈、栈上限 50；Restart 同种子布局一致/换种子不同；暂停期间 `elapsedActiveMs` 不增、恢复续算、模拟后台 10 分钟大 tick 不把离线时间计入 |
| `SnapMathTest` | 格心精确命中；半径 0.42 边界（距离 0.42 命中、0.43 null）；相邻格最近格不串；棋盘四角与向外吸附带；`snapCell` 对 n=3/4/5 的格中心坐标；归一化↔米坐标用 frame 正交基往返误差 < 1e-6；`isCorrect` 判定 |
| `PuzzleLayoutTest` | 三种难度片数 N²、targetCell 双射覆盖；同种子 `trayOrder`/`scatterPoses` 逐值一致；散片两两中心距 ≥ 1.05×片宽；所有散点在 1.2 m 半径内且不与棋盘矩形重叠（留 0.02 m）；拒绝采样在极端 frame 下不死循环；托盘槽位编号 0..N-1 不重复 |
| `JigsawEdgeTableTest` | 每条内部边两侧齿向互补（一片 tab 邻片必 blank）；外边界全直边；同种子边表稳定；不同种子至少有差异（统计断言）；齿深/齿宽参数在合法区间 |
| `CropGeometryTest` | 归一化裁剪矩形恒为 1:1 且 clamp 在 [0,1]；源像素映射往返；旋转 EXIF 后的尺寸交换处理（与 ImagePipeline 的 orientation 映射表一致） |
| `PuzzleClockTest` | 运行/暂停/恢复时间累计；多段暂停；`formatMmSs` 端点（0、59s、60s、3599s） |
| `BestStatsTest` | 同 imageKey+gridN 多次完成取 min 时间/min 步数（不同局时间与步数独立取 min）；完成计数；最近记录截断 20；跨难度键隔离；坏记录跳过不崩 |
| `PuzzleCodecTest` | save/records JSON 往返；缺字段给默认；坏 JSON 抛可捕获异常；未知 schemaVersion 处理；placement 多态（tray/board/scatter）编解码 |
| `PuzzleSaveStoreTest`（临时目录） | 原子写后 JSON 合法；`.bak` 为上一版；主文件损坏从 bak 恢复；主备皆坏隔离 `*.corrupt-*` 并返回新局；500 ms 合并写不丢最后状态 |
| `I18nCompletenessTest` | `PuzzleStrings` zh/en 字段与参数化键（`hint_used`、错误码）集合一致；扫描 main 源码确认除 `PuzzleStrings` 与 `res/` 外无用户可见中文字面量（注释允许） |
| `GalleryManifestTest` | `gallery.json` 14 条与 `assets/gallery/` 文件一一对应；每条 license 为 CC0-1.0/MIT 且 `ASSET_CREDITS.md` 有登记；图片为正方形或可裁剪、字节数与尺寸在预算内；音效文件与台账一一对应且可被 org.json/文件存在性断言 |
| `VendoredGeometryTest` | 复制的 `TraceGeometry` 射线-平面求交用已知平面/射线夹具断言交点与有界距离（2 cm–3 m 口径沿用内核） |

### 11.2 30 分钟自动对局模拟（`PuzzleSimulationTest`，任务明确要求）

这是**不依赖真机/adb** 的状态机长稳模拟：在 JVM 中以虚拟时钟加速运行 30 分钟游戏时间（测试实际秒级完成），用一个可复现的自动玩家 + 随机操作序列驱动 `PuzzleEngine`，验证状态机在长序列下的不变量与存档可靠性。

- **模拟器构成**（`sim/` 测试辅助，不进 APK）：`SimClock`（可快进的假时钟）、`AutoPlayer`（策略：① 优先用「已知正确格」策略——从状态读每片 target，直接对未锁片发 `Grab→Drag(目标格归一化坐标+小抖动)→Release`，抖动在 ±0.3 格内以覆盖吸附带；② 随机扰动策略——随机选片、随机落点（含棋盘外、相邻格、半径外）、随机 Hint/Undo/Pause/Resume/Restart（Restart 后重建引擎继续）；③ 存档演练——每 200 个意图把状态经 `PuzzleCodec` 序列化再反序列化（或写临时文件走 Store），断言恢复后不变量成立）。
- **30 分钟模拟脚本**：虚拟时长 1800 s，按每意图消耗 1–4 s 虚拟时间生成约 600–1200 个意图；覆盖至少 6 局（3×3/4×4/5×5 各 ≥1 局正常通关 + 若干被 Restart 打断的局）、≥ 30 次暂停/恢复、≥ 20 次撤销、≥ 10 次提示、≥ 5 次存档往返、≥ 3 次「主文件损坏→bak 恢复」注入。
- **通过断言**：① 任何时刻 2.3 节七条不变量成立（尤其 locked 单调、COMPLETED  iff 全锁、单次 Release 只改一片）；② 正常策略局必在虚拟时间内 COMPLETED 且记录写入；③ 随机非法/边界操作不抛异常、不产生负步数/越界格；④ 序列化往返后 pieces/placement/计时/moves 一致；⑤ 模拟结束后临时目录无残留锁、Store 可正常读取；⑥ 固定随机种子下模拟轨迹可复现（测试输出种子与意图序列摘要，失败可重放）。
- 另加一个**纯随机「猴子」模拟**（不追求通关，20 万次意图）作为压力测试，断言无崩溃与不变量（可放在 `@Tag("stress")`，CI  nightly 或本地手动跑）。
- 该模拟与真机 30 分钟 soak（第 12 章）互补：模拟证明状态机/存档在长操作序列下正确，soak 证明渲染/输入/内存/热在真机 30 分钟稳定。

### 11.3 仪器测试（`app/src/androidTest`，Space Pro；`assembleDebugAndroidTest`）

- `PuzzleManifestTest`：面板构建变体 Manifest 无 `INTERNET`、无 CAMERA/存储/眼动/手部权限；MR 权限 `com.picovr.permission.SPATIAL_DATA` 存在且为 `uses-permission`；`pico.spatial.use_experimental_api`、R1001 meta、LAUNCHER、全 configChanges、singleTask 断言。
- `ImagePipelineInstrumentedTest`：用 `assets` 内测试图（或生成的 Bitmap）验证 EXIF 旋转、降采样 sampleSize、裁剪输出尺寸、切片数量与每片尺寸；MediaStore 保存（debug 包可在设备验证）。
- `AssetInstrumentedTest`（QuietTestRunner，不启动空间窗口）：14 张 gallery JPG 可解码且尺寸达标；6–8 条 OGG + 合成 WAV 经 `AssetFileDescriptor`/`SoundPool` 加载成功、play 不抛。
- `PuzzleSaveInstrumentedTest`：真实 `filesDir/spatialpuzzle/` 原子写/备份/损坏恢复；SharedPreferences 默认值。
- 窗口 DSL、眼手/捏合、MR 面板数量、90 Hz 表现不做仪器自动化，列入 11.5 真机矩阵。

### 11.4 静态门禁与 CI

GitHub Actions（ubuntu-latest + JDK 21 + Android SDK 35）：`./gradlew testDebugUnitTest assembleDebug assembleRelease assembleDebugAndroidTest`；`node tools/spatial-lint/cli.mjs --strict .`；`python3 -I tools/vibelab_check.py`；`scripts/check-ip-gate.sh`、`scripts/zero-leak-audit.sh`、`scripts/verify-licenses.sh`；`python3 -I tools/build_gallery.py --check`（图库清单与产物一致）。本机构建口径同矩阵：`JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew --offline assembleDebug testDebugUnitTest`（路径以 focusspace SPEC §10.3 记录为准，Day1 核对本机 JDK 位置）。设备测试不在 CI。

### 11.5 真机手工验收矩阵（用户本人执行 adb 与佩戴）

- 三通道面板全流程各一遍：纯裸手眼手（不持手柄）、手柄射线、纯键盘，均走完「选内置 4×4 → 拼完 → 完成卡 → 保存图 → W2 看纪录 → 杀进程续局」。
- MR 专项（Day2 spike + Day9–10）：平面检测桌面/墙面各 ≥3 次成功率与耗时；16 面板与 25 面板同屏帧率/内存/窗口数；手柄抓取 25 片逐片；裸手注视+头射线通道拼完 3×3；平面遮挡/移出后的 RECOVERING 与回退；Stage 进出 10 次无泄漏。
- 图源专项：Photo Picker 选竖拍照片（EXIF）、SAF 选 U 盘/文件、从相册分享 Intent、GazeDrop 目录导入；4000×3000 大图解码内存。
- 无障碍/双语：zh/en × 浅色/深色高对比 × 标准/大字号截图回归；减少动效降级；60 dp 热区走查。
- 性能稳定：按第 10 章采集 gfxinfo/meminfo/thermal/启动；按第 12 章完成 soak。

---

## 12. 30 分钟稳定性方案（Soak 验收脚本）

对应赛事准入「连续运行 30 分钟无崩溃、卡死或数据丢失」（`docs/CONTESTS_AND_AWARDS.md` 第 49 行；`docs/GAME_MATRIX.md` DoD 第 8 行）。提交/上架前在 Space Pro 真机（PICO OS 6、Spatial SDK 6.3.4）执行至少一轮完整脚本化 + 真人佩戴循环，报告存产品仓 `docs/soak-spatialpuzzle-<date>.md`（设备序列号脱敏，不进公开仓）。按任务约束 Agent 不运行 adb；以下命令由用户本人执行，Agent 负责脚本、判据与报告模板。

**底层自动监护**：

```sh
spacepro xr soak-test --package io.github.boulea7.spatialpuzzle \
  --duration 1800 --interval 30 --json | tee docs/soak-spatialpuzzle-<date>-auto.json
```

`~/.local/bin/spacepro` 存在；`soak-test` 参数口径（`--package` 必填、`--duration` 默认 1800、`--interval` 默认 30、`--json`，轮询 PID 存活、PSS 趋势、logcat FATAL/ANR）见 focusspace-SPEC 第 9 章与 `spacepro xr soak-test --help`（2026-12-04 矩阵文档核验）。它不替代业务循环。

**30 分钟业务循环（6 轮，每轮 4–6 分钟）**：

1. 冷启动：`am start -W` 记 TotalTime；首屏核对默认内置图 4×4、计时 00:00、Augment 胶囊。
2. 面板对局轮：依次开 3×3（拼完）、4×4（拼 ≥12 片后暂停）、5×5（拼 ≥8 片）；每片用三通道混合操作（眼手/手柄/键盘各若干）；中途用提示 3 次、撤销 5 次、参考图三档切换、暂停/继续 4 次、重开 2 次（一次同种子、一次换种子）。
3. 图源轮：Photo Picker 选 1 张竖拍大图 + SAF 选 1 张 + 分享 Intent 1 张 + GazeDrop 目录导入 1 张；各走裁剪与开局；制造一次坏 URI/不可读文件核对错误文案不崩。
4. MR 房间轮（≥2 轮，桌面与墙面各一）：授予/拒绝 SPATIAL_DATA 各一次（拒绝后验证回退面板）；桌面 4×4 完整拼完一局（手柄主通道 + 裸手视线通道拼 ≥3 片）；墙面 3×3 一局；平面丢失演练（用手/物体遮挡或移开平面）核对 RECOVERING；「聚拢散片」2 次；Stage 进出累计 ≥10 次。
5. 多窗与设置轮：W2 打开核对图库/纪录与 W1 一致；W2 开关全程 ≥30 次；设置 Subwindow 开关 ≥10 次；语言中→EN→中；高对比/大字号/减动效/音效触觉开关各切换；Esc/手柄 B 返回优先级逐层验证。
6. 持久化演练（≥2 次）：`adb shell am force-stop io.github.boulea7.spatialpuzzle` 后重启，核对「继续上一局」片位/计时/moves/锁定数；debug 包经 `run-as` 制造主存档损坏，验证 `.bak` 恢复与主备皆坏隔离；完成 2 局后核对 `puzzle-records.json` 与 W2 最佳。
7. 每 5 分钟采样：

```sh
adb shell dumpsys meminfo io.github.boulea7.spatialpuzzle | grep -E "TOTAL PSS|TOTAL RSS"
adb shell dumpsys gfxinfo io.github.boulea7.spatialpuzzle | grep -E "Total frames|Janky frames|90th|95th|99th"
adb shell dumpsys thermalservice | grep -E "mStatus|ThermalStatus" | head
adb shell 'for z in /sys/class/thermal/thermal_zone*; do echo "$z $(cat $z/type) $(cat $z/temp)"; done'
adb logcat -d | grep -E "FATAL EXCEPTION|ANR in|E AndroidRuntime|PlaneTracking|SpatialView|SoundPool" | tail -80
```

**通过标准（全部满足才可提交）**：30 分钟 0 崩溃、0 ANR、无卡死；进程除 force-stop 演练外始终存活；W2 开关 30 次与 Stage 进出 10 次窗口/实体数恒定；PSS 第 5 分钟后稳态、末 10 分钟均值增长 < 20% 无单调泄漏；帧率达第 10 章预算（MR 5×5 若降级则记录）；热无 throttling 且温度趋平；存档多次原子写合法、kill 不丢局；连拼 25 片无漏计/误合并；音效无丢拍；`PuzzleSimulationTest`（含 30 分钟模拟）全绿、spatial-lint strict 0 error、三门禁通过。另录 < 3 分钟真实实录，前 15 秒固定钩子：「MR 透视桌面散片 → 射线抓起 → 格位高亮 → 松手锁定音/触觉 → 完整图淡入 → 面板双窗与图库联动」。

---

## 13. 验收标准（评审可逐项验证）

**功能正确性**

- [ ] 全新安装冷启动 ≤ 3 s 进 W1；默认 4×4 内置图可立即操作；无任何权限弹窗（面板模式）。
- [ ] 3×3/4×4/5×5 各能从选图到完成走通；片数、目标格、锁定数与状态机一致；完成当且仅当全部对位。
- [ ] 错误吸附（放到错误格）有吸附反馈但不锁定、可再移动；**不存在任何两片自动合并/连锁锁定**（对照「拼接误合并」差评）。
- [ ] 吸附半径与高亮符合 2.4 常量；键盘纯键盘可完成一局（Tab/方向键/Enter/H/U/P/Esc）。
- [ ] 计时暂停/后台/杀进程续局准确（不把离线时间计入）；步数只增；撤销只回退非锁定放置。
- [ ] 14 张内置图全部可开局；4 条用户图片通道至少各验证 1 次；EXIF 竖拍方向正确。
- [ ] 最佳纪录按图+难度分别保存时间/步数 min，杀进程保留；W2 与完成卡一致。
- [ ] 中英切换全 UI 即时生效且杀进程保留；i18n 键齐全测试绿。

**空间与多窗**

- [ ] W1 + W2 可在 Shared Space 同屏可见并分别操作；W2 固定 id 单例、开关 30 次窗口数恒定。
- [ ] MR 模式在 Space Pro 真机可检测桌面与墙面平面并锚定棋盘；散片分布在真实平面上；手柄通道完成 4×4；裸手注视+头射线通道完成 ≥3 片；无平面时可回退面板模式且不崩。
- [ ] 平面丢失进入 RECOVERING，恢复后局状态不丢；Stage 进出 10 次无实体/协程/句柄泄漏。
- [ ] 所有可点元素 ≥ 60 dp、有 semantics；spatial-lint --strict 0 error；高对比/大字号/减动效下无截断。

**工程与合规**

- [ ] `testDebugUnitTest` 全绿，含 `PuzzleEngineTest`、`SnapMathTest`、`PuzzleLayoutTest` 与 `PuzzleSimulationTest`（30 分钟虚拟模拟 + 不变量断言）；`assembleDebug/Release/AndroidTest` 通过。
- [ ] `check-ip-gate.sh`（app/store/仓根物料无对标产品名与第三方 IP 词）、`zero-leak-audit.sh`（无序列号/IP/密钥/个人信息）、`verify-licenses.sh`（无 copyleft 依赖）通过。
- [ ] 飞行模式全流程可用；`dumpsys package` 权限与 7.4 一致（面板零权限、MR 仅 SPATIAL_DATA）；无 INTERNET。
- [ ] `ASSET_CREDITS.md` 与实际图音文件一一对应，许可全部 CC0-1.0/MIT/自有；THIRD_PARTY_NOTICES 含 tracing-table MIT 来源 commit。
- [ ] 30 分钟真机 soak 报告满足第 12 章全部通过标准；APK 仅 arm64-v8a、16 KB 对齐、R1001 三层图标通过 vibelab_check。
- [ ] 商店物料按第 14 章齐备；隐私政策含 `{{发行主体}}`/`{{联系邮箱}}`/`{{隐私政策网址}}` 占位替换后的真实信息；提交由用户本人执行。

---

## 14. 商店素材与上架物料

规格基准复用 `~/Developer/Personal/focusspace-xr/docs/VIBELAB_RULES.md` §5 物料硬规格与 `vibelab.yaml` Schema（与 cloudbreath/tracespace 同模板；`docs/CONTESTS_AND_AWARDS.md` 第 15–16 行赛程口径）。物料管线直接复用 focusspace-xr 的 `tools/make_icon.py`、`make_poster.py`（Pillow + 仓内 `tools/fonts/NotoSansSC-VF.ttf`，Noto Sans SC 为 SIL OFL 1.1）与 `vibelab_check.py`，替换为 SpatialPuzzle 原创「散片归位」品牌源与 §5.1 色板（暖纸白 `#F7F2E7`、拼图蓝 `#2F6FED`、松绿 `#2E9E6B`、完成金 `#E0A93B`、深棕墨 `#2B2620`）。品牌图形为原创：一块带齿边的拼图碎片 + 磁吸对位的格位角标，不模仿任何对标应用图标。

### 14.1 物料规格与交付物（`store/`）

| 物料 | 硬规格 | SpatialPuzzle 交付物 | 时点 |
| --- | --- | --- | --- |
| Vibe Lab 图标 `app.icon` | JPG/PNG 精确 1024×1024、≤4 MB、sRGB、去 EXIF | `store/icon-1024.jpg`（原创齿片 + 格位） | Day10 脚本产出，校验 |
| 宽海报 `app.landscape`（必填） | JPG 精确 2560×1440（16:9）、≤5 MB | `store/poster-2560x1440.jpg`：MR 透视桌面散片 + 一格高亮归位名场面 + 4–6 字大标题「把照片拼回房间」；标题高 ≥ 画面 6%；右下留平台 UI 安全区 | 缓冲期用真机截图重渲染 |
| 方海报（赛事/商店） | JPG 1024×1024、≤5 MB | `store/square-poster-1024.jpg` | 缓冲期 |
| 详情图 `app.detail_images`（1–7 张） | JPG/PNG 精确 2560×1440、单张 ≤5 MB | 至少 1 张真机 MR 截图；建议 3 张叙事：①MR 桌面散片与高亮吸附 ②面板 4×4 拖拽 + 参考图 ③W2 图库（14 张原创场景 + 相册照片）与战绩双窗；脚本 mock 仅占位，提交前换真机截图 | Day9 采集，冻结前定稿 |
| 实录视频（强烈建议） | MP4 H.264 1080p/1440p、单个 ≤500 MB、最多 3 个；<3 分钟真实实录、前 3 秒无片头、严禁 AI 概念片 | `store/spatialpuzzle-demo.mp4`：前 15 秒固定钩子（MR 散片→射线抓起→格位亮→锁定音触觉→整图）；配乐只用 CC0/自合成 | 缓冲期剪辑，用户本人录屏 |
| 包内 R1001 图标 | PXRC-Package-R1001 三层 1024 PNG + SDF 深度掩码 + `icon.3d.list/icon.sdf.list`；`layer_0` 内切圆 alpha=255 | `app/src/main/res/drawable/icon_3d_layer_{0,1,2}.png`、`icon_3d_sdf_{0,1,2}.png`、`mipmap-xxxhdpi/ic_spatial_launcher.png`、`values/drawables_3d.xml` | Day1 随壳，Day10 换品牌重生成 |
| 16 KB 对齐 | `zipalign -c -P 16`；ELF `p_align ≥ 0x4000`；ABI 仅 arm64-v8a | 无自研 `.so`；checker 自动校验 | Day12 release |
| 简体中文隐私政策 | 可正常打开、与详情页一致；含处理目的/方式/范围、权限、第三方共享、查询删除撤回、联系方式 | `PRIVACY.md`（§7.4 口径），发布前替换 `{{发行主体}}`、`{{联系邮箱}}`、`{{隐私政策网址}}` | Day12 定稿 |

### 14.2 `vibelab.yaml` 关键字段（实现锁定后填真实值，模板从 focusspace-xr 复制改）

- `app.name`：`空间拼图 SpatialPuzzle`（≤50 字符；赛事前缀不放名称）。`app.slogan` ≤80 字符，拟「把你的照片切成拼图，在 MR 桌面或墙面散片拼合；14 张原创场景图，全离线开源。」
- `app.description` ≤1000 字符，Markdown 仅允许 H1–H3、加粗、列表、超链接、代码块；若投中国区赛事，首行 `【PICO Space Program 参赛作品】`（前缀精确位置 12-18 对照当期表单/FAQ 复核，矩阵既有口径见 `docs/GAME_MATRIX.md` 第 230 行）；正文覆盖 20 项 MVP、双模式、多窗、三通道、MIT、离线隐私与 CC0 台账。
- `app.category: game`；`app.tags` 从 `vibelab_rules.json` 官方标签字典选最贴近休闲/益智的键（12-17/提交前对照当期枚举确认）。
- `version.name: "0.1.0"`；`version.notes` 列首个版本能力、单测/模拟数与 soak 结论；`version.review_notes` 写评审路径（模拟器走面板：启动→选 3×3→拖拽拼完→W2；真机走 MR）。
- `build.repo_url: https://github.com/Boulea7/spatialpuzzle-xr`（建仓后确认）、`repo_visibility: public`、`tech_stack: android_spatial`；`ai_tool: "Claude Code"`；`ai_model` 按实际生产链如实填写（大扇出以 Haiku 为主力、关键评审 Sonnet/主代理）。
- `build.features` 只勾真机已验证且有降级路径的能力：`controller_support`（手柄/键盘等价）；MR 平面/透视能力按 SDK 枚举与真机结论勾选；**不勾** `hand_tracking`/`eye_tracking`（v1.0 不申请追踪运行时权限、不读关节/眼动数据）。
- 团队扩展段：`working_dir: "."`（仓库根即 Gradle 根、单 Application module）、`command: "./gradlew assembleRelease"`、`apk_path: "app/build/outputs/apk/release/app-release-unsigned.apk"`、`abi: ["arm64-v8a"]`、`min_sdk: 32`、`compile_sdk: 35`、`target_sdk: 35`、`page_size_kb: 16`、`spatial.sdk: "com.pico.spatial:bom:6.3.4"`、`icon_spec: "PXRC-Package-R1001"`、`experimental_api: true`、`containers: [{id: "MainPlanarWindow", form: "planar"}, {id: "puzzle_gallery", form: "planar"}]`，Stage `SpatialPuzzleRoom` 按 yaml schema 支持情况登记。

### 14.3 分发节奏与提交检查

- 本规格按 RANKING 第三波排期（2027 Q1）：实现完成后先上 Vibe Lab/Early Access 收集评论（评论→GitHub issue→版本说明闭环，基准见 RANKING §3.6 Depthray 110/110 回复）；全球 Devpost「Build with AI」赛区 **2027-02-01 12:00 PT** 截止，官方模拟器 + `pico-cli` 可评审，面板模式是模拟器评审主路径（`docs/CONTESTS_AND_AWARDS.md` 第 16 行）；若 12-19 前人力提前完成且过 soak，可按第一波口径由用户本人决定是否追加中国区提交（不影响既有第一波条目）。
- 提交前总检查：`vibelab_check.py` 无 FAIL；全测试与三门禁绿；物料过规格；GitHub 公开仓含 LICENSE/NOTICE/CREDITS/PRIVACY/README/CI；zero-leak 扫描；锁 40 位 Commit SHA 与 APK SHA-256；准入六条自查（可安装启动退出恢复、三分钟主流程、soak 报告、无阻断、无侵权/隐私风险、物料齐备）；**建仓、commit/push、adb 安装、Vibe Lab/赛事提交均由用户本人执行或逐项授权；Agent 只写代码/文档/脚本、跑 JVM 测试与静态门禁、产出物料源文件**（与任务约束一致）。

---

## 15. 风险与对策

| # | 风险 | 概率 | 影响 | 对策 / 验证 |
| --- | --- | --- | --- | --- |
| R1 | MR 模式 16–27 个 AttachmentPanel 同屏超出系统面板/合成预算，帧率或内存不达标——本规格最大技术未知 | 中 | 高（差异化卖点） | Day2 面板数量 spike（9/16/25 各一次，采 gfxinfo/meminfo/窗口数）；降级顺序 8.4：MR 限 3×3/4×4 → ECS 纹理平面（先核 API）→ 伪 MR 兜底且文案如实；面板模式始终完整可玩，不把 MR 作为评审唯一路径 |
| R2 | 手柄射线在 SpatialView 世界坐标中的位姿/命中通路与 Compose 面板指针事件映射不确定；裸手「注视+头射线带片」手感生硬 | 中 | 高 | Day1 对照 `examples/controller-tracker-harness` 与 SDK 6.3.4 API 写最小 spike；主交互同时提供 HUD 按钮/D-pad 与键盘等价；真机三通道矩阵验收；裸手直接拖拽列 v1.1，不申请手部权限硬做 |
| R3 | 平面检测在 Space Pro 彩色透视下对低纹理桌面/白墙失败或锚点漂移，MR 开局卡死 | 中 | 中 | 复用 tracing-table 已验证的 PlaneTracking 订阅/3.5 s 快照/失效逻辑；候选平面列表 + 手动切换；无平面 3.5 s 回退面板；RECOVERING 宽限 5 s；soak 含遮挡/移出演练；文案给可执行建议（换纹理表面/光线） |
| R4 | 吸附误判导致「拼接误合并/错锁」——直接命中魔法拼图差评，是品类信任点 | 低 | 高 | 状态机逐片判定、无任何自动合并路径（不变量测试 + 30 分钟模拟断言）；吸附半径 0.42 格留间隙；吸附≠锁定（错误格只磁吸不锁定、无成功音/金边）；`SnapMathTest` 边界全覆盖；真机 25 片逐片核对 |
| R5 | 图片管线 OOM/EXIF 方向错误/大图切片慢，用户照片体验差 | 中 | 中 | inSampleSize 降采样 + 2048 上限；ExifInterface；IO 线程；切片缓存；`ImagePipelineInstrumentedTest` 用 4000×3000 夹具；内存预算第 10 章 |
| R6 | 存档损坏/杀进程丢局，或 MR 世界位姿跨会话失效 | 低 | 高 | 原子写+bak+corrupt 隔离（复用矩阵 Store 模式与测试）；MR 位姿不持久化、按种子与逻辑格重派生；force-stop 演练入 soak；30 分钟模拟含序列化往返与损坏注入 |
| R7 | 素材/许可瑕疵：CC0 台账不全、误用平台许可照片或第三方 IP 图、PICO SDK 二进制误入库 | 低 | 中 | 内置图只取 manifest 明确 CC0 的 ambientCG/Kenney 与原创生成；`ASSET_CREDITS.md` + `GalleryManifestTest`；IP 门禁脚本；`.gitignore` 排除 `*.aar`；Day1/Day12 两次许可核验 |
| R8 | 12-19 窗口人力被第一波四条目占满，SpatialPuzzle 排期滑移 | 高（排期事实） | 低 | RANKING 已把本项排第三波（2027 Q1）；本 SPEC 冻结 20 项与不做清单，可由 haiku 子代理按任务卡扇出、sonnet/主代理评审关键状态机与 MR spike；目标窗口 2027-02-01 Devpost + Vibe Lab，不抢 12-19 资源 |
| R9 | 子代理扇出实现把状态机写成 UI 状态、纯逻辑被 Android 依赖污染，测试无法 JVM 跑 | 中 | 中 | 第 8.3 分层硬约束：domain 零 Android import（CI 加 grep/依赖检查）；任务卡按第 11 章测试类拆分，先写状态机与测试再写 UI；合并前全量单测 + 模拟 + 门禁，关键路径主代理评审 |
| R10 | 30 分钟佩戴热/疲劳或 MR 内容范围过大引发眩晕 | 中 | 中 | 内容限平面 1.2 m 内、坐姿可玩、无相机运动、减动效降级；soak 采热/帧；MR 会话建议 ≤15 分钟；团队佩戴记录 SSQ 主观反馈（待实测） |
| R11 | 评审环境无 Space Pro（Devpost 模拟器/视频评审），MR 卖点不可见 | 中 | 中 | 面板模式在模拟器与桌面构建完整可通关（评审路径写进 review_notes）；实录视频前 15 秒 MR 钩子；README 写清三通道与构建；全球赛区模拟器路径由 pico-cli 验证（`docs/CONTESTS_AND_AWARDS.md` 第 16 行） |
| R12 | 品牌/商店信息占位符未替换、隐私政策与问卷口径不一致、物料尺寸返工 | 低 | 中 | 第 14 章物料规格与 yaml 字段清单；`{{发行主体}}`/`{{联系邮箱}}`/`{{隐私政策网址}}` 在提交检查单中列为必替换项；复用 focusspace 已过校验的物料脚本与 vibelab_check |

---

## 16. 任务分解表与里程碑

### 16.1 WBS 任务分解（任务号 = 第 4 章功能项与第 11 章测试追踪号）

| 任务号 | 任务 | 主要产物 | 验收（可验证） | 估算人日 | 可扇出 |
| --- | --- | --- | --- | --- | --- |
| T0 | 建仓与壳基线 | `spatialpuzzle-xr` 仓、MIT、CI、vibelab 校验器、spatial-lint、R1001 meta、依赖 catalog | assembleDebug 绿；vibelab_check 无 FAIL；CI 骨架绿 | 1.0 | 是（haiku） |
| T1 | 领域状态机 + 几何 | `domain/puzzle/*` 全部纯 Kotlin | 11.1 表中 Engine/Snap/Layout/Edge/Clock 测试全绿 | 2.0 | 是（先写测试） |
| T2 | 30 分钟模拟与猴子测试 | `PuzzleSimulationTest` + sim 辅助 | 1800 s 虚拟模拟 6 局 + 20 万意图猴子全过、种子可复现 | 1.0 | 是 |
| T3 | 存储与战绩 | Save/Records/Codec/Store + 测试 | 往返/损坏/恢复测试绿；force-stop 续局（设备联调） | 1.0 | 是 |
| T4 | 图片管线与图库 | ImagePipeline/CropGeometry/GalleryIndex/MediaStoreSaver + `build_gallery.py` + 14 资产 | GalleryManifestTest；EXIF/降采样仪器测试；ASSET_CREDITS | 1.5 | 是 |
| T5 | Controller + i18n + Tokens | PuzzleController/StateFlow、双语表、色板、设置键 | I18nCompletenessTest；设置持久化 | 1.0 | 是 |
| T6 | 面板对局 UI | PuzzleDesk/PuzzleSurface/PiecePainter/ControlBar/CropScreen/CompleteCard | 桌面构建可通关 3×3；spatial-lint 0 error | 2.5 | 是（关键交互主代理评审） |
| T7 | W2 图库战绩窗 + 设置 Subwindow + Augment | GalleryWindow/RecordsView/SettingsSubwindow/胶囊 | W2 开关 30 次窗口数恒定；双语/无障碍走查 | 1.0 | 是 |
| T8 | 音效触觉 | PuzzleSoundPlayer + 资产台账 + SpatialHapticFeedback 复制 | AssetInstrumentedTest；连拼不丢音 | 0.5 | 是 |
| T9 | MR 内核 vendoring + spike | mr/vendored/tracing 快照 + **面板数量/手柄通路 spike 报告** | VendoredGeometryTest 绿；spike 结论回写 2.6/8.4 | 1.5 | 部分（spike 需真机+主代理） |
| T10 | MR 房间模式 | PuzzleRoomStage/Runtime/RoomPanels/MrHudPanel + 三通道 | 真机桌面/墙面各一局 4×4；回退与 RECOVERING | 3.0 | 否（关键路径，sonnet/主代理） |
| T11 | 真机验收与修 bug | 三通道矩阵、性能采样、soak 报告 | 第 12 章通过标准全满足 | 2.0（含用户佩戴时段） | 否（用户执行 adb/佩戴） |
| T12 | 物料与提交包 | 图标/海报/详情图/视频脚本、vibelab.yaml、README/PRIVACY/NOTICES、Release APK + SHA | 第 14 章检查单全过；三门禁 + zero-leak | 1.5 | 是（物料脚本） |

合计约 **18.5 人日**（含真机与物料；RANKING §3.8 的 S–M 2–4 周口径对应 1–2 人并行约 2–3 周日历；haiku 扇出 T0–T8/T12、sonnet/主代理守 T1/T6/T9/T10 关键路径）。

### 16.2 里程碑（开工日 D1 待定；建议 2026-12-20 后启动，对齐第三波与 Devpost 2027-02-01）

| 日 | 可验证产物 |
| --- | --- |
| D1 | T0 建仓壳基线 + T1 状态机开工；记录 tracing-table 来源 commit；`check-ip-gate` 脚本就位 |
| D2 | T1/T2 状态机、几何、30 分钟模拟全绿；**T9 MR spike 方案与最小工程**（面板数量/手柄通路）在真机或排期窗口验证并回写本文 |
| D3 | T3/T5 存储战绩、Controller、i18n/Tokens 与单测绿 |
| D4–D5 | T4 图片管线 + 14 张内置图入库与台账；T8 音效触觉接入 |
| D6–D8 | T6 面板对局 UI 全流程（桌面 + 真机面板三通道）；T7 W2/设置/胶囊；spatial-lint strict 0 error |
| D9–D10 | T9/T10 MR 房间模式集成；真机第一轮（平面、三通道、面板数量闸门）；修阻断 |
| D11 | T11 30 分钟 soak + 性能/热/内存采样 + 回归；T12 物料首版（R1001/海报/详情图/实录） |
| D12 | Release 构建、对齐/签名检查、文档定稿、锁定 Commit；用户本人执行安装验收与 Vibe Lab/Devpost 提交准备 |
| 缓冲 | 评论/真机问题修复；Devpost 材料（英文简介、评审路径、模拟器验证）；若提前完成且用户决定，可评估 12-19 中国区追加提交（不挤占第一波） |

分工边界：Agent 写代码/文档/脚本、跑 JVM 单测与静态门禁、产出物料源文件；**adb 安装与真机佩戴、soak 执行、git commit/push、建仓公开、Vibe Lab/Devpost/赛事提交均由用户本人执行或明确授权**；本任务（撰写本 SPEC）只写本文件，不修改仓库其他文件、不运行 adb、不推送。

---

## 17. 参考来源（核验记录）

**本仓文档（相对仓库根 `docs/`，2026-12-04 读取）**

- `docs/clones/RANKING.md`：§2 总表第 8 名行（第 45 行）、§3.8 spatial-puzzle 评分与 MVP 一句话（第 128–134 行）、§4 第三波排期（第 212 行）、§5.1 许可红线（第 228–256 行）、§5.2 商标/IP 禁用清单含拼图巡游/Puzzling Places（第 261–264 行）、§5.3 素材数据红线（第 266–272 行）、§5.4 可复用自有资产（第 274–278 行）。
- `docs/clones/focusspace-SPEC.md`：格式模板（15 章粒度、功能清单/交互映射/多窗/架构/许可表/数据模型/性能预算/soak/测试/里程碑/风险/物料/来源写法）；其引用的 cloudbreath 壳、`vibelab_check.py`、音频 helper 模式。
- `docs/clones/tracespace-SPEC.md`：Stage/Mixed/`Immersion(0,0,100)`/`StageStyle.Mixed`/SPATIAL_DATA 权限（第 108、139、173、249–254 行）、`SpatialView`+AttachmentPanel+ECS 复用表（第 103、203–206 行）、W2 窗口与返回优先级模式。
- `docs/GAME_MATRIX.md`：游戏生产六阶段流水线、DoD 12 条（第 235–248 行）、CC0 资产库事实（第 146、178–185 行）、spatial-lint/soak/工具链底座（第 149–151 行）、WebXR 赛道口径待核（第 137 行）。
- `docs/SPATIAL_GAME_STUDIES.md`：「一次动作看得见变化，一局结束留下可带走的内容」设计原则（第 5 行）；Cubism/拼图巡游商店页与 Kenney CC0、PICO 交互/手追踪/空间容器/锚点文档链接（第 5、46、48、52 行）；第 50 行记录「拿另一份干净安装打开同一份数据」的社区交换原则。
- `docs/research/claude-sweep/pico-store-clones.md`：拼图巡游商店数据（第 99 行）、不正面复刻判断（第 205 行）、退款制度（第 20、213–214 行）。
- `docs/CONTESTS_AND_AWARDS.md`：中国区 2026-12-19 09:00 截止/真机测期 12-04–12-18/多窗口基本要求/30 分钟红线/奖金（第 15、30、48–49 行）；Devpost 2027-02-01 与模拟器评审（第 16 行）；COI 合规（第 93–95 行）。
- `docs/handoff/INTENT_GAPS_20261204.md` Q08（第 94–99 行）：本 SPEC 的任务来源与 PhotoSpace 共壳评估要求。
- `docs/SM8850P_OFFLINE_BENCHMARKS.md`：Space Pro 硬件与内存基线（文件本次确认存在）。
- `tools/spatial-lint/cli.mjs`、`scripts/zero-leak-audit.sh`（本次确认存在）；`~/.local/bin/spacepro`（存在，soak-test 口径见 focusspace-SPEC 第 9 章）。

**本机同级仓库与资产库（绝对路径，2026-12-04 读取/列目录/读文件核验）**

- `~/Developer/Personal/pico-space-pro-kit/examples/tracing-table/app/src/main/kotlin/dev/spacepro/tracing/`：`TraceTracking.kt`（PlaneTrackingManager/HMDTrackingProvider/3.5 s 快照/Mutex）、`TraceScene.kt`（SpatialView/AttachmentPanel/ECS/相机锚定 HUD/`paperTransform` 1 mm 抬升/`TraceStage.close`）、`TraceGeometry.kt`；`app/src/main/AndroidManifest.xml` 第 9 行 `com.picovr.permission.SPATIAL_DATA`。
- `~/Developer/Personal/pico-asset-library/CATALOG.md` 与各 `LICENSE_NOTES.md`：资产规模与 CC0 分布；`ambientcg/LICENSE_NOTES.md` 第 17 行 CC0 声明；`kenney/interface-sounds/License.txt` CC0 文本；具体图音文件存在性经 `ls`/`find` 核对（路径见 3.3 与 6.1 表）。
- `~/Developer/Personal/focusspace-xr/`（`docs/SPEC.md`、`docs/VIBELAB_RULES.md`、`tools/vibelab_check.py`、`tools/make_icon.py`、`tools/make_poster.py`、`PRIVACY.md`）与 `~/Developer/Personal/tracespace-xr/`（同构仓，含 LICENSE/PRIVACY/vibelab.yaml/store/tools）：壳、物料管线与隐私文本基线。

**公开网页（RANKING/SPATIAL_GAME_STUDIES 已记录的来源，本规格不新增未核数据）**

- 拼图巡游 PICO 商店页 `https://store.picoxr.com/cn/detail/1/2870`；Cubism 商店页 `https://store-global.picoxr.com/global/detail/1/2367`。
- Kenney 许可 `https://kenney.nl/support`；Kenney Interface Sounds/Impact Sounds/Skyboxes Space 资产页 `https://kenney.nl/assets/interface-sounds`、`https://kenney.nl/assets/impact-sounds`、`https://kenney.nl/assets/skyboxes-space`；ambientCG `https://ambientcg.com/` 与 CC0 法律文本 `https://creativecommons.org/publicdomain/zero/1.0/legalcode`。
- PICO 空间锚点 `https://developer.picoxr.com/document/spatial-sdk/spatial-anchor/`；空间容器与 Space State `https://developer.picoxr.com/document/spatial-sdk/learn-about-spatial-containers-and-space-states/`；PICO 交互说明 `https://developer.picoxr.com/document/web/interaction/`；WebXR 放置样例 `https://immersive-web.github.io/webxr-samples/hit-test-anchors.html`；PICO Space Program 规则 PDF `https://spaceprogram-cn.picoxr.com/docs/pico-space-program-rules.pdf`；Devpost 赛区 `https://pico-space-program.devpost.com/`。

> 本文件第 1–17 章共同构成 SpatialPuzzle 的产品、玩法、交互、数据、测试、验收与提交依据。实现阶段如发现 Spatial SDK 6.3.4 真机行为与本文描述有出入（重点：2.6 碎片 AttachmentPanel 数量上限与手柄世界射线通路、裸手注视带片手感、Mixed Stage 中 W1/W2 同屏行为、90 Hz 下 25 面板成本），以 Space Pro 真机验证过的能力为准，先回写本文再改代码。所有定量评分与商店数据截止 2026-12-04 调研口径；标注「待核/待实测」的项不得在实现中当作已验证事实。
