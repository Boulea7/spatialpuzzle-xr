# 空间拼图 SpatialPuzzle — 实际交付产品规格（as-built）

> 本文件描述 v0.1.0 **代码中实际存在并经测试的产品**，不是规划稿。
> 完整干净室调研与建造工作包规格见 [CLONE_SPEC.md](CLONE_SPEC.md)
> （外部权威 SPEC 的仓内工作副本，其中 WP/T 编号为建造计划）；
> 3 分钟路演见 [ROADSHOW.md](ROADSHOW.md)；真机浸泡协议见 [SOAK_CHECKLIST.md](SOAK_CHECKLIST.md)。
> 最后核对日期：2026-12-04。

## 1. 产品身份

| 项 | 值 |
| --- | --- |
| 名称 | 空间拼图（SpatialPuzzle） |
| 包名 / applicationId | `io.github.boulea7.spatialpuzzle`（CLONE_SPEC 第 8 章精确包名） |
| 启动标签 | `空间拼图`（`app_name`，中英表均有） |
| 版本 | versionName `0.1.0`（versionCode 1） |
| 许可证 | MIT（产品代码与 `tools/` 脚本；Copyright (c) 2026 Boulea7） |
| 仓库 | <https://github.com/Boulea7/spatialpuzzle-xr> |
| 平台 | PICO Space Pro / PICO OS 6；PICO Spatial SDK BOM `com.pico.spatial:bom:6.3.4` |
| 构建基线 | Kotlin 2.1.20、AGP 8.13.2、Gradle 8.13、JDK 21（CI 亦 JDK 21）；compileSdk/targetSdk 35、minSdk 32；ABI 仅 `arm64-v8a`；16 KB 页对齐 |

## 2. 交付范围与诚实状态

**已交付（v0.1.0，面板模式第一切片，WP1–WP10）**：完整可玩的拼图闭环、双窗口 +
设置子窗、双语与三主题、14 张内置图与四通道导入、战绩/续局持久化、CC0 音效与
触觉钩子、MR 纯 Kotlin 内核与全部 JVM 测试、确定性长稳模拟、商店物料与 CI 门禁。

**未交付（明确 deferred，不在商店文案声明）**：MR 房间模式的真机运行时
（Spatial Stage / `SpatialView` / AttachmentPanel 散片实体 / PlaneTracking provider
接入 / `com.picovr.permission.SPATIAL_DATA` 运行时申请）。该部分需要 Space Pro
真机；当前只交付可 JVM 测试的平面/坐标纯内核（见 §10）。Agent 工作流不运行 adb、
不安装 APK、不做真机验收；30 分钟真机协议已备好（SOAK_CHECKLIST），真机结果由
使用者执行后归档。

## 3. 窗口与信息架构（至少两个窗口，SPEC 窗口计划）

| 窗口 / 表面 | 稳定 id / 尺寸 | 内容 |
| --- | --- | --- |
| W1 主拼图桌 | `MainPlanarWindow`，Manifest 元数据默认 1280×860dp（最小 960×640），Form.Planar | 品牌头、难度分段 3×3/4×4/5×5、语言切换、图库入口、设置齿轮；单一 Canvas 棋盘 + 右侧碎片托盘；底部控制条（用时/步数/已拼 n² 与 参考图/提示/撤销/暂停/重开） |
| W2 图库战绩窗 | `puzzle_gallery`，`WindowContainer` 760×880dp | 「内置图库 / 战绩」分段；14 内置图 + 用户图卡片（每图 3/4/5 最佳用时与步数）；难度选择与「开始拼图」；导入入口与失败横幅；战绩页（每难度最佳、累计完成、最近 20 局）；清除数据 |
| 设置 Subwindow | 360dp 宽 | 语言即时切换；三主题；三档字号（1.0/1.15/1.3 fontScale）；减少动效；提示音开关、音量滑块、触觉开关；齿边（经典 Jigsaw/方片）；参考图四档不透明度（关/淡/中/浓）；隐私政策/开源许可/素材台账本地法律屏；版本 0.1.0；清除全部数据（二次确认） |
| 首启引导 | W1 上的 `OnboardingOverlay`，三步（选图与难度 / 操作 / 开始），可跳过 | 步骤点 + 跳过/下一步 |
| 底部状态胶囊 | `StatusCapsuleContent`，420×140dp | 品牌图符 + `4×4 · 04:12 · 3/16` 式难度·计时·进度 |
| 对局浮层 | 完成卡、暂停层、确认框、裁剪屏 | 完成卡含整图缩略、用时/步数/提示、新纪录徽章、保存完成图/再拼一张/换张图/查看战绩 |

导航由 `LocalSpatialNavigator` / `LocalSpatialNavigator` 幂等打开 W2；返回路由
（完成卡 → 清除确认 → 设置/法律 → 引导 → 图库 → Activity）经 OnBackInvoked 与
`BackHandler` 逐层消费，支持 Esc 与手柄 B。

## 4. 拼图状态机与规则（`domain/puzzle/`，纯 Kotlin 零 Android import）

- 网格：`3×3` / `4×4` / `5×5`（9/16/25 片）。
- 布局：`PuzzleLayout` 用 `java.util.Random(seed)` 做确定性 Fisher–Yates 托盘顺序与
  片→目标格双射；同种子可复现，Restart 可同种子或换种子。
- 齿边：`JigsawEdgeTable` 生成每边凸/凹/平与几何；`CropGeometry` 提供 Path 裁剪与
  方片圆角两种形态。
- 吸附：`SnapMath` 吸附半径 0.42 格（边界带）；**吸附 ≠ 正确**——只有片内容与目标格
  对位才进入锁定；锁定单调不可逆，锁定即清除该片撤销条目；**绝不相邻自动合并**。
- 交互状态：`PuzzleEngine` 单一 reducer（Intent/Event），`PuzzleController` 是唯一
  意图入口并合并端口（时钟、存档、记录、音效、触觉）。
- 辅助：撤销栈上限 50；提示为橙色标记 3 秒有限消失；参考图四档透明度。
- 计时：`PuzzleClock` 采用「已结算活跃时长 + RUNNING 锚点」，暂停缺口不计；
  COMPLETED 当且仅当 n² 片全锁，随后写战绩。
- 不变量与压力：`PuzzleInvariants` 七项不变量；`SoakSimulationTest`（种子
  20261204，45 虚拟分钟、1018 意图、8 局三档通关、暂停 34 对、撤销 22、提示 43、
  存档往返 9、损坏注入 3、两遍哈希一致）与 `PuzzleMonkeyStressTest`（200,000 随机
  意图、117 次重建、无异常）。

## 5. 图片库与导入管线（`data/`、`assets/gallery/`、`tools/build_gallery.py`）

- 内置 14 张：**全部为 `tools/gen_puzzle_art.py`（Pillow，固定种子 20261204）
  确定性绘制的原创场景插画（MIT）**——日落群山、夜城灯火、海港灯塔、林间狐狸、
  沙漠星夜、星际行星、几何曼陀罗、锦鲤池塘、热气球田野、雪夜小屋、抽象色场、
  繁花野地、橘猫、小机器人；每张画满整个 1536×1536 画布以保证各难度每片可辨识。
  统一 1536×1536 JPEG q85，`gallery.json` 登记 id/中英标题/来源/许可/种子；
  `build_gallery.py --check`、`tools/test_gallery_catalog.py` 与 Kotlin
  `GalleryManifestTest`/`I18nCompletenessTest` 校验生成器、catalog、manifest 与
  `ASSET_CREDITS.md` 一致。首个版本的 10 张 CC0 纹理/天空盒因切片后内容近似已
  退役，来源历史保留在 `ASSET_CREDITS.md`。
- 四导入通道：系统 Photo Picker、SAF（`ACTION_OPEN_DOCUMENT`）、系统分享
  （Manifest `SEND image/*` intent-filter）、GazeDrop 收件箱目录。
- 导入副本仅写应用私有 `files/spatialpuzzle/images/<imageId>/source.jpg`；
  `ImagePipeline` 负责解码/EXIF/降采样/裁剪数学；坏 URI、选择器不可用、空收件箱均有
  横幅与重试；用户图可删除（私有副本 + 索引）。
- 完成图经 MediaStore 保存到 `Pictures/SpatialPuzzle/`，无需存储权限。

## 6. 持久化与数据

- `AtomicJsonStore`：临时文件 + fsync + 旧主文件转 `.bak` + 原子 rename；
  损坏文件隔离为 `*.corrupt-*`。
- `PuzzleSaveStore` 恢复链：主档 → `.bak` → 隔离新局；`PuzzleCodec` schemaVersion=1
  （真实 org.json，测试依赖）。
- `PuzzleRecordsStore`：最多 500 条，坏条跳过；`BestStats` 按图片×难度聚合最佳
  用时与最少步数；图库卡片展示与战绩页最近 20 局。
- `SettingsPrefs`（SharedPreferences `spatialpuzzle_settings`）+ `PuzzleSettings.coerced()`
  档位钳制；`PuzzleApplication` 在 onStopped 时 flush。
- `android:allowBackup="false"`。

## 7. 交互、无障碍与输入等价

- 所有用户可见字符串经 `i18n/PuzzleStrings.kt` 中英银行；缺键即编译错误，
  `I18nCompletenessTest` 扫描主源码无表外 CJK 字面量；设置切换语言下一帧生效、
  不重建 Activity。
- 令牌 `tokens/PuzzleTokens.kt`：暖纸白 `#F7F2E7`、棋盘底 `#EFE6D2`、拼图蓝
  `#2F6FED`、松绿 `#2E9E6B`、候选青蓝 `#38BDF8`、提示暖橙 `#E8833A`、完成金
  `#E0A93B`、深棕墨 `#2B2620`；三主题（浅色液态玻璃/深色/实底高对比）。
- 可点元素热区 ≥60dp（`HitTargetMin`），带 contentDescription / Role / stateDescription；
  `SemanticsWiringGateTest` 与 `DeskLayoutTest` 钉死语义与布局契约。
- 键盘路由 `ui/BoardKeyRouting`：H/U/P/R/T/G、方向键 + Enter、Tab 焦点环、Esc 返回；
  手柄射线/扳机与凝视捏合走同一 Compose clickable 链；`WindowIdContractTest` 钉窗口 id。
- 视觉规则：白色液态玻璃、无黑边、柔和打光与阴影；营销图与截图均为浅色品牌面
  （深色/高对比是应用内可选主题）。

## 8. 音频与触觉（`audio/`、`spatial/`）

- `PuzzleSoundPlayer`：应用级 SoundPool（maxStreams=12、`USAGE_ASSISTANCE_SONIFICATION`、
  AssetFileDescriptor 预加载、全 try/catch 静默降级）；资产为 8 条 Kenney CC0 OGG +
  `tools/gen_puzzle_audio.py` 固定种子合成的 `complete_arpeggio.wav`。
- `AudioCueMapping` 纯表七类 cue 固定增益（CLICK/GRAB/SNAP/LOCK/HINT/COMPLETE/ERROR）；
  `AudioCueMappingTest` 与 `AssetLedgerTest` 钉映射与资产台账。
- `SpatialHapticFeedback`（改编自矩阵 MIT helper）+ `HapticPreset`/
  `PuzzleHapticPresets`（GRAB 32ms/220Hz/14、SNAP 45/180/18、LOCK 60/160/22、
  完成双脉冲 90ms，区间钳制）；`HapticPuzzlePort` 读设置并 try/catch；两 WindowContainer
  注入 `LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration`。

## 9. 权限与隐私（与 Manifest 一致）

- 面板 Manifest **零真实 `uses-permission`**：无 `INTERNET`、无存储/相机/麦克风/
  眼动/手部权限；AndroidX 生成的 DYNAMIC_RECEIVER 签名权限节点被 `tools:node="remove"`
  移除。`ManifestGateTest` 断言：无 INTERNET、无 CAMERA/存储/眼动/手部权限、
  `pico.spatial.use_experimental_api=1`、R1001 `icon.3d.list`/`icon.sdf.list` meta、
  LAUNCHER、全 configChanges、singleTask。
- 隐私政策 `PRIVACY.md` 中英双语，逐项对应 Manifest 与数据路径；无网络/账号/收集。
- MR 的 `com.picovr.permission.SPATIAL_DATA` 不在当前 Manifest，未来真机包运行时申请、
  拒绝可回退面板。

## 10. MR 纯 Kotlin 内核（已测试，真机运行时 deferred）

- `mr/PlaneCandidate.kt` / `PlaneSelector.kt`：PlaneKind 分类、0.6 m² 门槛、
  1.96 m² 优选、桌面 y 0.6–1.1 / 墙中心 y 0.8–1.8、score + id tie-break。
- `mr/BoardFrameFactory.kt`：水平 normal=(0,1,0)；垂直 up=(0,1,0)、normal 朝玩家、
  right=up×normal 右手系、中心沿 normal 抬 1mm、宽高=boardMeters。
- `mr/PlaneRecovery.kt`：SEARCHING/TRACKING/RECOVERING/FAILED；300ms stale/移除 →
  RECOVERING 保留最后 frame；5000ms 宽限；搜索 3500ms 超时。
- `mr/MrCoordinateBridge.kt` + `mr/vendored/{measure,tracing}`（快照自
  tracing-table-xr SHA `6223af34aed4cf79429edf750eaa26dbd5cac621`，MIT，带
  SPATIALPUZZLE-VENDOR 头与 THIRD_PARTY_NOTICES 登记）：有界射线/多边形求交 +
  SnapMath 归一化，往返误差 <1e-6。
- 测试：`PlaneRecoveryTest`、`PlaneSelectorTest`、`BoardFrameFactoryTest`、
  `MrCoordinateBridgeTest`、`VendoredGeometryTest` 等共 58 个 MR/几何相关测试。

## 11. 图标与商店物料（`store/`、`tools/make_icon.py`、`tools/make_store_assets.py`）

- 商店图标 `store/icon-1024.jpg`：1024×1024 JPEG ≤4 MiB，原创「蓝齿片 + 松绿对勾徽标 +
  完成金圆点」品牌图形，Pillow 矢量绘制，无第三方美术。
- 包内 R1001（PXRC-Package-R1001）三层 1024 PNG：
  `app/src/main/res/drawable/icon_3d_layer_{0,1,2}.png`（layer0 全不透明暖纸底、
  layer1 蓝齿片、layer2 对勾徽标+金点）与 `icon_3d_sdf_{0,1,2}.png` 深度掩码；
  启动器 `mipmap-xxxhdpi/ic_spatial_launcher.png`；`values/drawables_3d.xml` 声明
  `icon_3d_list` / `icon_sdf_list` 数组，Manifest 以 `icon.3d.list` /
  `icon.sdf.list` meta 引用；`vibelab.yaml` 记 `icon_spec: PXRC-Package-R1001`。
- 营销物料：`poster-2560x1440.jpg`、`square-poster-1024.jpg`、
  `detail-1..4.jpg`（均 2560×1440；detail-4 为英文对局台），由真实 Roborazzi
  Compose 帧 `store/screens/real-*.png` 合成；18 张真实帧覆盖 W1 中英、W1 3×3/5×5
  布局回归、W2 中英、设置完整列、引导、完成卡、裁剪、胶囊、骨架与三主题令牌；
  全部帧由 `:app:recordStoreScreens` 用解码真实打包 JPEG 的夹具渲染。
- 所有中文文字用仓内 `tools/fonts/NotoSansSC-VF.ttf`（SIL OFL 1.1，仅脚本使用，
  不打进 APK）。

## 12. 测试、门禁与 CI

- JVM 单测 **268 个、0 失败 0 错误**（`app/build/test-results/testDebugUnitTest/*.xml`
  统计），含 Robolectric + Roborazzi 真实 Compose 截图测试（PNG 经 IHDR 精确尺寸与
  人工目检）。
- 本机门禁（Temurin 21、`--offline`）：
  `./gradlew testDebugUnitTest assembleRelease` 成功；
  `node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .`
  → 0 error / 0 warning（126 文件）；
  `python3 -I -m unittest discover -s tools` → 58 tests OK（1 skipped）；
  `python3 -I tools/build_gallery.py --check` PASS；
  `bash scripts/check-ip-gate.sh`、`bash scripts/zero-leak-audit.sh` 通过；
  `python3 -I <vibelab-starter>/tools/vibelab_check.py <repo>` →
  **PASS 24 · WARN 1（gitignored `local.properties`）· FAIL 0**。
- CI（`.github/workflows/ci.yml`）四 job：android-tests（testDebugUnitTest +
  assembleDebug/Release）、spatial-lint strict、python-tools（unittest + py_compile）、
  release-checks（gallery 台账、工具单测、IP/零泄漏/许可门禁、vibelab --apk）。
- 合规：`scripts/check-ip-gate.sh` 扫描 `app/`、`store/` 与仓根物料的对标产品名/
  影视游戏 IP 词；`docs/` 调研白名单。产品代码、资源、商店文案无第三方 IP 名称。

## 13. 待真机验证清单（不夸大为已验证）

1. Space Pro 上安装 Release/Debug APK，按 SOAK_CHECKLIST §2 完成 30 分钟六轮循环，
   采集内存/帧率/热/存活/崩溃与数据完整性（准入：30 分钟无崩溃、卡死、数据丢失）。
2. 真机凝视/捏合/手柄射线拖拽与 60dp 热区、焦点环、键盘兜底的人体工学核对。
3. SoundPool 音效与触觉硬件输出、音量/开关实际生效。
4. 两 WindowContainer 同屏位置、尺寸与 Z-order；R1001 图标在 PICO 启动器/3D 图标
   管线的实际呈现（SDF 由 PICO 工具链最终生成的环节）。
5. MR Stage 真机包（deferred）：SPATIAL_DATA 授权流、平面追踪、散片运行时与
   30 分钟 MR 轮。
