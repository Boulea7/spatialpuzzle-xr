# SpatialPuzzle 空间拼图

一款面向 PICO Space Pro / PICO OS 6 的**离线、无账号、无数据收集**开源空间拼图
（MIT）。把你自己的照片（系统照片选择器 / SAF / 分享 Intent / GazeDrop 收件箱，
仅存应用私有目录）或内置 **14 张原创 Pillow 场景插画**（日落群山、夜城、灯塔、
狐狸、沙漠、行星、曼陀罗、锦鲤、热气球、雪屋、色场、花野、橘猫、机器人）切成
**3×3 / 4×4 / 5×5** 网格，在原生 Spatial Compose 白色液态玻璃面板里拖拽/捏合
拼合：松手按 0.42 格半径吸附，内容对位才逐片锁定，绝不相邻自动合并；带种子
洗牌、计时、步数、提示、撤销、暂停/恢复、重开、参考图四档、按图按难度最佳纪录
与续局存档。反馈包含 CC0 音效（SoundPool）与触觉预设钩子。MR 房间模式的**纯
Kotlin 平面分类 / Frame 构造 / 跟踪恢复状态机 / 射线-坐标桥内核与 58 个几何
测试已在仓内**，真实 Stage/SpatialView 运行时需 Space Pro 真机，列为后续
deferred 包。

- 包名：`io.github.boulea7.spatialpuzzle`（SPEC 第 8 章精确包名）
- 启动标签：**空间拼图**（SpatialPuzzle）；Launcher Activity
  `.platform.PuzzleActivity`，`MainPlanarWindow` 元数据 1280×860dp
- 技术栈：Kotlin 2.1.20 + AGP 8.13.2 + Gradle 8.13 + PICO Spatial SDK BOM 6.3.4
  （Spatial Compose），JDK 21 本地构建 / CI JDK 21，`minSdk 32`、
  `compileSdk/targetSdk 35`，仅 `arm64-v8a`
- 许可证：产品代码与 `tools/` 脚本、14 张原创场景图片、合成完成音整体 **MIT**
  （Copyright (c) 2026 Boulea7，见 [LICENSE](LICENSE)）；8 条 Kenney CC0 OGG
  音效见 [ASSET_CREDITS.md](ASSET_CREDITS.md)（首个版本的 10 张 CC0 纹理已因
  拼图辨识度不足被 14 张原创场景替换，来源台账保留在该文件历史说明中）；
  复用的矩阵 MIT 代码与 vendored 几何内核见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)；
  Noto Sans SC 字体为 SIL OFL 1.1（仅仓库物料脚本使用，不打进 APK）
- 隐私：见 [PRIVACY.md](PRIVACY.md)。面板 Manifest **零真实
  `uses-permission`、无 INTERNET**（Photo Picker/SAF/MediaStore 均为系统
  授权通路）；MR 的 `com.picovr.permission.SPATIAL_DATA` 不在当前 Manifest，
  待真机 Stage 包在用户进入房间时运行时申请、拒绝可回退面板

> 合规门禁 `scripts/check-ip-gate.sh` 对 `app/`、`store/` 与仓根物料扫描
> 第三方对标产品名与影视/游戏 IP 词表；完整调研与建造规格在
> [docs/CLONE_SPEC.md](docs/CLONE_SPEC.md)（`docs/` 为门禁白名单，其中引用的对标
> 名称仅用于功能调研）；当前实际交付内容的简明产品规格见
> [docs/SPEC.md](docs/SPEC.md)，3 分钟路演脚本见 [docs/ROADSHOW.md](docs/ROADSHOW.md)。

## 快速上手与输入方式

安装 Debug/Release APK 后在 PICO Space Pro（或兼容 Android 设备）应用库启动
**空间拼图**：首启是三步引导（选图与难度 → 操作方式 → 开始），可随时「跳过引导」；
引导后进入 W1 主拼图桌，右上角「图库 / Gallery」打开 W2 图库战绩窗（两窗同屏），
齿轮打开 360dp 设置子窗。

| 动作 | 凝视 + 捏合 / 手柄 | 键盘（兜底，所有动作等价） |
| --- | --- | --- |
| 抓起 / 拖动碎片 | 凝视碎片至高亮后捏合，或手柄射线指向碎片扣扳机拖动；越过 touch slop 才抓起 | `Tab` 移动焦点环到碎片/控件，`Enter` 抓起/放下；方向键移动当前碎片 |
| 吸附 / 锁定 | 靠近格位 0.42 格半径自动吸附；内容对位才松绿描边锁定 | 方向键逐格移动，靠近自动吸附；`Enter` 放下 |
| 提示 | 点底部「提示 / Hint」按钮 | `H` |
| 撤销 | 点「撤销 / Undo」 | `U`（撤销栈上限 50） |
| 暂停 / 继续 | 点「暂停 / Pause」 | `P` |
| 重开 | 点「重开 / Restart」（同种子） | `R` |
| 参考图透明度 | 点「参考图 / Reference」循环四档 | `T` |
| 打开图库 / 第二窗口 | 点顶部「图库 / Gallery」 | `G` |
| 返回 / 关闭逐层 | 手柄 B 键或屏幕关闭钮 | `Esc`（OnBackInvoked 同链：完成卡→确认框→设置→引导→图库→退出） |
| 语言切换 | 设置子窗「语言」分段（中文 / English，下一帧生效） | `Tab` + `Enter` 操作分段控件 |

所有可点元素热区 ≥60dp 并带 contentDescription；每个 gaze/pinch 动作都有键盘或手柄
等价通道（`SemanticsWiringGateTest` / `BoardKeyRoutingTest` 钉死）。手柄射线与凝视
hover 走标准 Compose 点击链；抓取/吸附/锁定有固定增益音效（可在设置关音量/提示音）
与触觉预设（可关），hover 扫过不发马达噪音（Zero-Hover 配置注入）。

## 已交付功能（面板 MVP 第一切片，WP1–WP10）

- **双窗口 + 设置 Subwindow + 胶囊**：W1 主拼图桌 `DefaultWindowContainer`
  （1280×860dp，最小 960×640）与 W2 图库战绩窗 `WindowContainer(id=puzzle_gallery,
  760×880dp)` 稳定 id 幂等同屏；W1 右侧 360dp 设置 Subwindow；底部状态胶囊；
  首启三步引导与可关闭提示条；返回路由（完成卡→确认框→设置→引导→图库→
  Activity）逐层消费，支持 Esc / 手柄 B / OnBackInvoked。
- **完整对局状态机**（`domain/puzzle/`，纯 Kotlin 零 Android import）：
  3×3/4×4/5×5、`java.util.Random(seed)` 确定性 Fisher–Yates 托盘顺序与
  片目标双射；0.42 格吸附半径（边界带）；吸附≠正确，对位才锁定（单调、
  锁定即清该片撤销条目）；撤销栈上限 50；提示 3s 标记；计时为
  「已结算活跃时长 + RUNNING 锚点」模型，暂停缺口不计；Restart 同种子/换种子；
  COMPLETED 当且仅当 n² 全锁并落战绩。
- **W1 真实对局台**：单一 Canvas + touch slop 拖拽、Jigsaw 齿边裁剪几何、
  锁定弹簧/金边脉冲、完成卡（新纪录徽章、保存整图到 `Pictures/SpatialPuzzle`
  经 MediaStore 无需权限、再拼一张/换图/查看战绩）、确认框、暂停层、
  裁剪屏、参考图四档透明度、控制条与全部语义描述；键盘/手柄等价路由
  （H/U/P/R/T/G、方向键+Enter、焦点环）。
- **W2 图库战绩窗**：14 张原创场景插画（Pillow 脚本固定种子生成）网格 + 用户导入图；
  每图 3/4/5 最佳用时/最少步数与完成数、最近 20 局；四导入通道
  （Photo Picker / SAF / 分享 Intent / GazeDrop 目录）+ 坏 URI/选择器
  失败横幅；用户图删除（私有副本 + 索引）；战绩页与清除全部数据。
- **数据层**：`AtomicJsonStore`（tmp+fsync+旧主→`.bak`+原子 rename+
  `*.corrupt-*` 隔离）、`PuzzleSaveStore` 恢复链（主→bak→隔离新局）、
  `PuzzleRecordsStore`（500 上限、坏条跳过）、`PuzzleCodec`（schemaVersion=1、
  真实 org.json 测试依赖）、`SettingsPrefs`（SharedPreferences）与
  `PuzzleSettings.coerced()` 档位钳制。
- **双语与视觉**：所有用户可见字符串经 `i18n/PuzzleStrings.kt` 中英银行
  （缺键即编译错误 + I18nCompletenessTest 扫描主源码无表外 CJK 字面量）；
  暖纸白液态玻璃令牌、三主题（浅色/深色/高对比）、三档字号、减少动效；
  可点元素 ≥60dp、间距/破坏性间距契约；spatial-lint strict 0。
- **音频与触觉（WP9）**：`audio/PuzzleSoundPlayer` 应用级 SoundPool
  （maxStreams=12、`USAGE_ASSISTANCE_SONIFICATION`、AssetFileDescriptor
  预加载、全 try/catch 静默降级、release）；`AudioCueMapping` 纯表
  （CLICK .25 / GRAB .3 / SNAP .4 / LOCK confirmation .5 + wood .35 /
  HINT .3 / COMPLETE 合成琶音 .6 / ERROR .3，暂停重开 click_003 .3）；
  `SoundPuzzlePort` 实时读音效开关与音量并实现控制器 `PuzzleSoundPort`。
  `spatial/SpatialHapticFeedback`（改编自矩阵 MIT helper）+
  `HapticPreset`/`PuzzleHapticPresets`（GRAB 32/220/14、SNAP 45/180/18、
  LOCK 60/160/22、完成 LOCK 双脉冲 90ms，区间钳制）+ `HapticPuzzlePort`
  （读 `hapticsEnabled`、平台调用 try/catch、Compose attach）；两 WindowContainer
  注入 `LocalControllerHapticConfiguration provides ZeroHoverBuzzHapticConfiguration`。
- **MR 纯 Kotlin 内核（WP9，deferred 真机运行时）**：`mr/PlaneCandidate.kt`
  （PlaneKind 分类、0.6 m² 门槛、1.96 m² 优选、桌面 y 0.6–1.1 / 墙中心
  y 0.8–1.8、score + id tie-break）、`mr/BoardFrameFactory.kt`（水平
  normal=(0,1,0)；垂直 up=(0,1,0)、normal 朝玩家、right=up×normal 右手系、
  中心沿 normal 抬 1mm、宽高=boardMeters）、`mr/PlaneRecovery.kt`
  （SEARCHING/TRACKING/RECOVERING/FAILED；300ms stale/移除→RECOVERING
  保留最后 frame；5000ms 宽限；搜索 3500ms 超时）、`mr/MrCoordinateBridge.kt`
  （vendored 有界射线/多边形求交 + SnapMath 归一化，往返 <1e-6）；
  `mr/vendored/{measure,tracing}` 快照自 tracing-table-xr
  SHA `6223af34aed4cf79429edf750eaa26dbd5cac621`（MIT，带
  SPATIALPUZZLE-VENDOR 头与 THIRD_PARTY_NOTICES 登记）。**不包含**
  Stage/SpatialView/AttachmentPanel 运行时代码——那需要 Space Pro 真机与
  SPATIAL_DATA 权限，是后续真机包。
- **长稳与压力（WP10）**：`state/SoakSimulationTest` 45 虚拟分钟种子浸泡
  （固定种子 20261204、1018 意图、8 局三档通关、34 暂停对、22 撤销、
  43 提示、9 存档往返、3 损坏注入、两遍确定性哈希一致、墙钟 ~0.1s）；
  `state/PuzzleMonkeyStressTest` 200,000 随机意图（117 次随机 n 重建、
  全不变量、墙钟 ~0.5s）；`platform/ManifestGateTest` 钉死零权限 Manifest；
  `docs/SOAK_CHECKLIST.md` 真机 30 分钟协议与本次模拟真实输出。

## 测试结果（2026-12-04 本机 Temurin 21 离线）

- `./gradlew --offline clean testDebugUnitTest assembleDebug assembleRelease`
  全绿；JVM 单测 **268 个用例、0 失败、0 错误**（统计自
  `app/build/test-results/testDebugUnitTest/*.xml`），覆盖领域状态机/几何、
  数据 codec/Store、i18n 契约、UI 路由/语义/窗口契约、音频映射与资产台账、
  触觉预设、vendored 几何、MR 四个内核、Soak/Monkey、Manifest 门禁，以及
  Roborazzi + Robolectric 真实 Compose 树截图（PNG 经 IHDR 尺寸与人工
  目检）。
- Soak / Monkey 真实摘要见 [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md) §5。
- `node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .`
  0 error / 0 warning；`scripts/check-ip-gate.sh`、`scripts/zero-leak-audit.sh`、
  `scripts/verify-licenses.sh` 退出 0；`python3 -I tools/build_gallery.py --check`
  PASS；`python3 -I -m unittest discover -s tools` 全绿；
  vibelab 校验器 `FAIL 0`。

## 本地构建与测试（离线矩阵基线）

需要 JDK 21 与 Android SDK（Platform 35、Build-Tools 35.0.0）。路径按
`$HOME` 书写，不写入已提交文件：

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

# 全量清理 + 单测 + Debug/Release APK（离线；依赖已在本机 Gradle 缓存）
./gradlew --offline clean testDebugUnitTest assembleDebug assembleRelease

# 仅跑 WP10 长稳/猴子/Manifest 门禁
./gradlew --offline :app:testDebugUnitTest \
  --tests "io.github.boulea7.spatialpuzzle.state.SoakSimulationTest" \
  --tests "io.github.boulea7.spatialpuzzle.state.PuzzleMonkeyStressTest" \
  --tests "io.github.boulea7.spatialpuzzle.platform.ManifestGateTest"

# 仅 WP9 音频/触觉/MR 纯逻辑
./gradlew --offline :app:testDebugUnitTest \
  --tests "io.github.boulea7.spatialpuzzle.audio.*" \
  --tests "io.github.boulea7.spatialpuzzle.spatial.PuzzleHapticPresetsTest" \
  --tests "io.github.boulea7.spatialpuzzle.mr.*"

# 渲染全部 18 张真实 Compose 帧到 store/screens/real-*.png（Roborazzi + Robolectric；
# 夹具解码仓内真实 14 张场景 JPEG；recordPuzzleScreens 是同过滤器兼容别名）
./gradlew --offline :app:recordStoreScreens
```

`local.properties`（仅 `sdk.dir=...`）只在本机存在且已被 `.gitignore`
忽略；CI 与 Vibe Lab 云构建自行提供 `ANDROID_HOME`。Release 默认产出未签名
`app/build/outputs/apk/release/app-release-unsigned.apk`；仅本机头显测试时
加 `-Pvibelab.localDebugSigning=true` 用 debug keystore 签名。

## 工具、素材与门禁

```sh
# Spatial UI / 人体工学好规（strict：warning 也失败）
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .

# 图片台账与 14 图一致性（标准库）
python3 -I tools/build_gallery.py --check
# 重新生成 14 张原创场景图片（需 Pillow，固定种子可复现）并归一/写清单
uv run --with pillow python3 tools/gen_puzzle_art.py
uv run --with pillow python3 tools/build_gallery.py
# 重新合成完成琶音（纯标准库，固定种子可复现）
python3 -I tools/gen_puzzle_audio.py

# Python 工具单测
python3 -I -m unittest discover -s tools

# Vibe Lab 清单校验（上游 starter 与仓内 vendored 两版）
python3 -I "$HOME/Developer/Personal/vibelab-starter/tools/vibelab_check.py" . \
  --apk app/build/outputs/apk/release/app-release-unsigned.apk
python3 -I tools/vibelab_check.py . --apk app/build/outputs/apk/release/app-release-unsigned.apk

# 合规门禁
bash scripts/check-ip-gate.sh
bash scripts/zero-leak-audit.sh
bash scripts/verify-licenses.sh
```

`tools/` 还包含 `make_icon.py` / `make_store_assets.py`（R1001 三层图标、
海报、详情帧）与 `spatial-lint/`（CE-001..CE-016 / SP-* 规则）。
商店物料与 `vibelab.yaml` 的描述只声明代码中已存在的能力；MR Stage 未交付
不在商店文案中声明 mixed_reality。

## 仓库结构（节选）

```
app/src/main/kotlin/io/github/boulea7/spatialpuzzle/
  PuzzleApplication.kt        # Application：PuzzleController.start + launch 窗口图 + onStopped flush
  app/                        # PuzzleController（唯一意图入口/事件→端口/存档合并）、PuzzleSettings、
                              #   SpatialPuzzleApp（两 WindowContainer + 触觉配置注入）、PuzzleUiState
  domain/puzzle/              # 纯 Kotlin 核心：Engine/Models/Intent/Event/Layout/SnapMath/Clock/Tuning
  domain/records/             # BestStats 聚合、PuzzleRecord
  data/                       # Codec、Save/Records/Gallery  Store、AtomicJsonStore、图片管线/导入
  i18n/PuzzleStrings.kt       # 中英双语数据类银行（含 MR 预留键）
  tokens/PuzzleTokens.kt      # 白色液态玻璃色板/热区/间距/窗口尺寸
  ui/                         # PuzzleDesk/BoardCanvas/ControlBar/GalleryWindow/SettingsSubwindow/
                              #   CompleteCard/Onboarding/Crop/Records/Screenshot 无关的生产 UI
  platform/                   # PuzzleActivity、Photo Picker/SAF 桥、SettingsPrefs、MediaStoreSaver
  audio/                      # AudioCueMapping（纯表）、PuzzleSoundPlayer（SoundPool）、SoundPuzzlePort
  spatial/                    # SpatialHapticFeedback + PuzzleHapticPresets + HapticPuzzlePort
  mr/                         # PlaneCandidate/PlaneSelector、BoardFrameFactory、PlaneRecovery、
                              #   MrCoordinateBridge；vendored/{measure,tracing} 几何快照
app/src/main/assets/
  gallery/                    # 14 张内置图 + gallery.json
  audio/                      # 8 条 Kenney CC0 OGG + complete_arpeggio.wav（脚本合成）
  legal/                      # 四份法律/许可文本
app/src/test/kotlin/.../
  domain/ data/ i18n/ ui/ app/ platform/ audio/ spatial/ mr/   # 单元/契约/门禁测试
  screenshot/                 # Roborazzi 真实 Compose 树截图
  state/SoakSimulationTest.kt、PuzzleMonkeyStressTest.kt        # WP10 长稳/猴子
  sim/                        # PuzzleSimulator(AutoPlayer/SimClock)、PuzzleMonkey、PuzzleInvariants（不进 APK）
tools/                        # build_gallery/gen_puzzle_art/gen_puzzle_audio/make_icon/make_store_assets、
                              #   vibelab_check.py + 单测、spatial-lint/
scripts/                      # check-ip-gate / zero-leak-audit / verify-licenses
store/                        # 图标/海报/详情帧与 screens/real-*.png（截图管线产物）
docs/SPEC.md                  # 实际交付的简明产品规格（as-built）
docs/CLONE_SPEC.md            # 完整调研与建造规格（干净室 SPEC 工作副本）
docs/ROADSHOW.md              # 3 分钟路演分镜 + 10 问 Q&A + 评分映射 + 现场演示清单
docs/SOAK_CHECKLIST.md        # 30 分钟真机浸泡协议 + JVM 模拟真实结果
.github/workflows/ci.yml      # android-tests / spatial-lint / python-tools / release-checks
```

## MR 路线图（如实状态）

1. **已就位（WP9）**：平面候选分类与默认选择、桌面/墙面 BoardFrame 基向量
   构造、跟踪丢失/恢复/超时 reducer、射线↔归一化坐标桥、vendored 有界几何，
   全部纯 Kotlin + JVM 测试；MR 双语键已在字符串表。
2. **待真机包（deferred）**：PICO Spatial Stage / Mixed Stage 生命周期与
   PlaneTracking provider 接入、`SPATIAL_DATA` 运行时权限（授予/拒绝路径）、
   AttachmentPanel 棋盘与 ≤27 散片实体、手柄射线/裸手通道接
   `MrCoordinateBridge` → 同一 `SnapMath.snapCell` → PuzzleEngine、
   `PuzzleRoomRuntime.close()` 资源释放、Day2 面板数量/90Hz spike 与
   30 分钟 MR 轮（见 [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md) R6）。
   在此之前，评审路径以面板双窗完整玩法为准（`vibelab.yaml` review_notes）。

## 提交与协作约定

- 提交信息使用 `feat:/fix:/test:/docs:/chore:` 前缀，不带 Co-Authored-By
  或任何其他 trailer；不 push、不加 remote/tag、不运行 adb
  （真机安装/佩戴/提交由使用者本人执行）。
- 所有 Git 命令对本仓使用 `git -C <repo>`；提交身份取本仓 local config
  （与矩阵兄弟仓一致的个人身份）。
- `domain/puzzle/` 与 `mr/` 纯内核零 Android import（`mr/vendored` 同为
  纯 Kotlin），时钟与随机源注入，JVM 可测；Android 平台代码只在
  `audio/`、`spatial/`（Compose/SDK 边界）、`platform/`、`data/`。
- 所有用户可见字符串走中英双语表；可点元素 ≥60dp 并带 contentDescription，
  每个 gaze/pinch 动作都有键盘/手柄等价通道。
- 新增素材/依赖必须同步 `ASSET_CREDITS.md` / `THIRD_PARTY_NOTICES.md` 并过
  对应门禁；内置素材只用 CC0-1.0 或本项目原创（生成脚本在 `tools/`），
  不引入任何第三方游戏/影视 IP 名称、角色、美术或音效。

---

# SpatialPuzzle 空间拼图 — English summary

**SpatialPuzzle** is an offline, account-free, data-collection-free open-source
(MIT) spatial jigsaw game for PICO Space Pro / PICO OS 6, built with Kotlin 2.1.20,
AGP 8.13.2, Gradle 8.13 and the PICO Spatial SDK BOM 6.3.4 (Spatial Compose).
`minSdk 32`, `compile/targetSdk 35`, `arm64-v8a` only; package
`io.github.boulea7.spatialpuzzle`, launcher label **空间拼图 (SpatialPuzzle)**.

## What it does (v0.1.0 panel slice, fully shipped and tested)

- Cut your own photos (system Photo Picker, SAF file picker, system share intent, or
  the GazeDrop inbox — copies stay in app-private storage) or one of **14 bundled
  original Pillow scene illustrations** (sunset mountains, night city, lighthouse,
  fox, desert, planets, mandala, koi pond, balloons, snowy cabin, colour field,
  flower meadow, cat, robot) into **3×3, 4×4 or 5×5** grids.
- Drag jigsaw pieces on a single Canvas in a warm-paper white liquid-glass panel;
  pieces snap within a 0.42-cell radius and **lock only when the content matches the
  target cell** (never auto-merge neighbours). Seeded deterministic shuffle, active
  timer, move count, hints (3 s marker), undo (≤50), pause/resume, restart
  (same/new seed), four reference-image opacity levels, per-picture/per-difficulty
  best time and fewest-moves records, and atomic save/resume with `.bak` and
  corruption quarantine.
- **Two windows plus a settings subwindow**: W1 puzzle desk `MainPlanarWindow`
  (1280×860dp) and W2 gallery & records window `puzzle_gallery` (760×880dp) coexist
  via stable window ids; a 360dp settings subwindow offers instant zh/English
  switching, three themes (light liquid-glass / dark / high-contrast), three font
  scales, reduce-motion, sound volume/toggle and haptic toggle, edge style and
  reference opacity, in-app legal documents and clear-all-data.
- Spatial audio hooks (8 Kenney CC0 OGG cues + a seeded synthesized arpeggio via
  SoundPool with a fixed gain table) and haptic presets (grab/snap/lock + completion
  double pulse) with platform calls wrapped in try/catch and a Zero-Hover
  configuration so ray hover does not buzz.
- The MR room mode is **not** shipped as a runtime: only the pure-Kotlin placement
  kernel exists and is tested — plane classification, BoardFrame construction,
  tracking recovery state machine and ray↔coordinate bridge plus vendored bounded
  geometry (58 MR/geometry tests). The real Stage/SpatialView runtime needs a Space
  Pro headset and the `com.picovr.permission.SPATIAL_DATA` runtime permission; it is
  listed as a deferred package and is not claimed in the store manifest.

## How to play (all input paths are equivalent)

Gaze at a piece until it highlights and pinch, or point the controller ray and pull
the trigger to grab/drag; release near a cell to snap. Every gaze/pinch action has a
keyboard/controller fallback: `Tab`/`Enter` focus and activate, arrow keys move the
focused piece, `H` hint, `U` undo, `P` pause, `R` restart, `T` cycle reference
opacity, `G` open the gallery window, `Esc`/controller B walk the back stack
(completion card → confirm dialog → settings → onboarding → gallery → exit). All
touch targets are ≥60dp with content descriptions.

## Build and test

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --offline testDebugUnitTest assembleRelease   # required gate
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .
python3 -I -m unittest discover -s tools
python3 -I tools/build_gallery.py --check
bash scripts/check-ip-gate.sh && bash scripts/zero-leak-audit.sh
python3 -I "$HOME/Developer/Personal/vibelab-starter/tools/vibelab_check.py" .
```

Current verified state on this machine (2026-12-04, Temurin 21, offline):
**268 JVM unit tests, 0 failures/0 errors** (domain state machine/geometry, codec and
stores, i18n completeness, UI routing/semantics/window contracts, audio mapping and
asset ledger, haptic presets, MR kernels, 45-minute seeded soak simulation with
1018 intents and a 200,000-intent monkey stress test, Manifest zero-permission gate,
and Roborazzi/Robolectric real-Compose screenshot frames); `assembleRelease` succeeds;
spatial-lint strict reports 0 errors/0 warnings; the Vibe Lab checker reports
**PASS 24 · WARN 1 (gitignored local.properties) · FAIL 0**; Python tools 58 tests
pass; IP/leak/gallery gates pass. Store assets in `store/` (icon-1024.jpg,
square-poster-1024.jpg, poster-2560x1440.jpg, detail-1..4.jpg, 18 real
`screens/real-*.png`, and the in-package PXRC-Package-R1001 three-layer icon plus
SDF masks) are produced by committed Pillow scripts under `tools/`.

**Needs a real headset (not yet verified by the build agents)**: 30-minute on-device
soak, actual gaze/pinch/controller ergonomics, Spatial audio/haptic hardware output,
window placement and the deferred MR Stage. The headset protocol and risk-to-code
table are in [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md); the JVM soak/monkey
results are recorded in its §5.

## Privacy and license

No `INTERNET` permission, zero runtime permissions in the panel manifest, no account,
no analytics/ads/crash SDK, `allowBackup=false`; all user data stays in app-private
storage and the policy is bilingual in [PRIVACY.md](PRIVACY.md). Product code and
`tools/` scripts are MIT (Copyright (c) 2026 Boulea7, [LICENSE](LICENSE)); the 14
original scene pictures are MIT too, and the 8 Kenney CC0 sounds are credited in
[ASSET_CREDITS.md](ASSET_CREDITS.md) (the first build's 10 CC0 textures were
replaced by the 14 distinctive scenes for puzzle playability; their provenance is
kept in that ledger's history), vendored MIT geometry and notices in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
No third-party game/film IP names, characters or art appear in product code, resources
or store text.
