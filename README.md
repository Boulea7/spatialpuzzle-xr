# SpatialPuzzle 空间拼图

一款面向 PICO Space Pro / PICO OS 6 的**离线、无账号、无数据收集**开源空间拼图：
把你自己的照片（系统照片选择器 / SAF / 分享导入，仅存本机）或内置原创、CC0 图片
切成 3×3 / 4×4 / 5×5 网格，在原生 Spatial Compose 面板里拖拽拼合，松手按格位
吸附、内容对位才锁定；规划中的 MR 房间模式把棋盘锚定到真实桌面或墙面。

- 包名：`io.github.boulea7.spatialpuzzle`
- 启动标签：**空间拼图**（SpatialPuzzle）
- 技术栈：Kotlin 2.1.20 + AGP 8.13.2 + Gradle 8.13 + PICO Spatial SDK BOM 6.3.4
  （Spatial Compose），JDK 21 本地构建 / JDK 17 云构建，`minSdk 32`、
  `compileSdk/targetSdk 35`，仅 `arm64-v8a`。
- 许可证：产品代码与原创生成脚本/物料 **MIT**（见 [LICENSE](LICENSE)）；
  内置图音为原创或 CC0-1.0（台账随图库包落地 `ASSET_CREDITS.md`）；
  Noto Sans SC 字体为 SIL OFL 1.1（`tools/fonts/`）。
- 隐私：见 [PRIVACY.md](PRIVACY.md)。面板切片 Manifest **零 uses-permission、
  无 INTERNET**；MR 的 `SPATIAL_DATA` 权限留给后续 MR 包且运行时申请、可回退面板。

> 合规门禁脚本 `scripts/check-ip-gate.sh` 对 `app/`、`store/` 与仓根物料扫描
> 第三方对标产品名与影视/游戏 IP 词表；调研规格全文在 [docs/SPEC.md](docs/SPEC.md)
> （`docs/` 为门禁白名单，其中引用的对标名称仅用于功能调研）。

## 当前进度（按工作包推进）

- **WP1 脚手架与 CI（当前提交）**：可离线构建的 Gradle/Spatial 工程；
  W1 主拼图桌（`DefaultWindowContainer`，Manifest `MainPlanarWindow` 1280×860dp、
  最小 960×640）+ W2 图库战绩窗（固定 id `puzzle_gallery`，760×880dp）双窗骨架；
  暖纸白液态玻璃令牌 `PuzzleTokens`（SPEC §5.1 全色值 + `#211C16` 深色系 +
  60dp 热区 / 16dp 间距 / 24dp 破坏性间距）；中英双语字符串银行 `PuzzleStrings`
  与 `res/values*` 资源；原创 Pillow 品牌物料生成器 `tools/make_icon.py`
  （R1001 三层图标 + SDF 掩码 + 启动器图标 + 1024 图标 / 方海报 / 2560×1440
  宽海报与详情品牌帧）；Roborazzi 真实 Compose 树截图测试
  （`SkeletonScreenScreenshotTest`，中英 × W1/W2 四帧）；
  Vibe Lab 校验器、spatial-lint、零泄漏审计、IP 门禁、许可证扫描脚本与
  GitHub Actions 三 job（android-tests / spatial-lint / python-tools）。
- **WP2 领域核心（已提交）**：`domain/puzzle/` 纯 Kotlin、零 Android import
  （`PuzzleEngine` reducer + `PuzzleModels` / `PuzzleTuning` / `PuzzleClock` /
  `SnapMath` / `PuzzleIntent` / `PuzzleEvent`），规则钉死 SPEC §2.3/§2.4：
  READY 首次 Grab 自动开局、吸附半径 0.42 格（边界 0.42 命中 / 0.43 不命中）、
  吸附≠正确、对位锁定单调且清空该片撤销条目、仅非锁定位置变化入栈（上限 50）、
  暂停冻结并取消拖拽、暂停缺口不计活跃时长、COMPLETED 当且仅当 n² 全锁、
  非法意图返回同一 state 与空事件。JVM 测试 33 个领域用例（含
  `DomainLayerGuardTest` 隔离守卫；n=3/4/5 目标格通关脚本）+ 3 个双语契约用例，
  全量 `testDebugUnitTest` 共 40 个用例全绿。
- 后续（WP3+）：`PuzzleLayout` 种子散片/托盘生成与齿边几何、存储与战绩、
  图片管线与 14 张内置图、Controller/i18n 完整性、W1 对局 UI 与拖拽接入
  reducer、W2 图库/设置、音效触觉、MR 房间模式（`SnapMath` 的 BoardFrame
  平面换算与往返测试已就绪；Stage/SPATIAL_DATA/真实平面 spike 待 Space Pro
  头显与 vendored tracing 内核）、30 分钟 soak 与商店定稿。

本仓当前是**脚手架 + 领域层**阶段：应用可构建、可在 PICO 模拟器/头显安装启动
并看到双窗骨架；纯 Kotlin 对局规则已由 40 个 JVM 测试锁定，但可玩的拖拽 UI
在后续工作包接入；README 与 `vibelab.yaml` 只描述已存在的代码与物料。

## 本地构建（离线矩阵基线）

需要 JDK 21 与 Android SDK（Platform 35、Build-Tools 35.0.0）。本机路径按
`$HOME` 书写，不写入任何已提交文件：

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

# 全量单测 + Debug APK（离线；首次需本机 Gradle 缓存已有矩阵依赖）
./gradlew --offline clean testDebugUnitTest assembleDebug

# 仅领域层测试
./gradlew --offline :app:testDebugUnitTest \
  --tests "io.github.boulea7.spatialpuzzle.domain.puzzle.*"

# 渲染骨架截图到 store/screens/real-*.png（Roborazzi + Robolectric）
./gradlew --offline :app:recordStoreScreens

# Release（默认产出未签名 app-release-unsigned.apk；
# 仅本机头显测试时加 -Pvibelab.localDebugSigning=true 用 debug keystore 签名）
./gradlew --offline assembleRelease
```

`local.properties`（含 `sdk.dir=...`）仅本机存在且已被 `.gitignore` 忽略；
云构建与 CI 自行提供 `ANDROID_HOME`。

## 静态门禁与工具

```sh
# Spatial UI / 人体工学好规（strict：warning 也失败）
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .

# Vibe Lab 清单/物料/仓库规则（FAIL 必须为 0；WARN 仅 local.properties 等预期项）
# 上游校验器在 vibelab-starter 仓；仓内也 vendored 了同版 tools/vibelab_check.py
python3 -I "$HOME/Developer/Personal/vibelab-starter/tools/vibelab_check.py" .

# 仓库自带校验器与其 Python 单测
python3 -I tools/vibelab_check.py .
python3 -I -m unittest discover -s tools

# 合规门禁
bash scripts/check-ip-gate.sh
bash scripts/zero-leak-audit.sh
bash scripts/verify-licenses.sh
```

重新生成品牌物料（产物已入库，构建不依赖 Pillow）：

```sh
uv run --with pillow python tools/make_icon.py
```

## 仓库结构（节选）

```
app/src/main/kotlin/io/github/boulea7/spatialpuzzle/
  PuzzleApplication.kt        # Application：launch(::spatialPuzzleApp) + 生命周期 flush 钩子
  app/SpatialPuzzleApp.kt     # W1 DefaultWindowContainer + W2 puzzle_gallery WindowContainer
  app/PuzzleWindowIds.kt
  platform/PuzzleActivity.kt  # SpatialLaunchActivity + OnBackInvoked 回调（WP6 接 BackRouter）
  tokens/PuzzleTokens.kt      # SPEC §5.1 色板 / 热区 / 间距 / 窗口尺寸
  i18n/PuzzleStrings.kt       # 中英双语数据类银行 + forLocale（含 WP2 状态机文案）
  domain/puzzle/              # 纯 Kotlin 领域核心：模型/调参/时钟/SnapMath/Intent/Event/Engine
  ui/PuzzleDeskSkeleton.kt   # W1 骨架（品牌 Canvas、图库钮、语言切换、占位卡）
  ui/GalleryWindowSkeleton.kt  # W2 骨架（能力占位行）
  ui/BrandMark.kt             # 原创 Canvas 品牌齿片与棋盘预览
app/src/test/kotlin/.../domain/puzzle/  # Engine 20 不变量 + SnapMath 7 + Clock 5 + 分层守卫
app/src/test/kotlin/.../i18n/          # 双语逐字契约
app/src/test/kotlin/.../screenshot/  # Roborazzi 真实 Compose 树截图测试
tools/                        # vibelab_check、spatial-lint、make_icon、fonts/
scripts/                      # check-ip-gate / zero-leak-audit / verify-licenses
store/                        # R1001 源位图、图标、海报、详情帧、screens/
docs/SPEC.md                  # 完整建造规格（仓内工作副本）
```

## 提交与协作约定

- 提交信息使用 `feat:/fix:/test:/docs:/chore:` 前缀，不带联名尾注；
- 不 push、不加 remote/tag、不运行 adb（真机安装/佩戴/提交由使用者本人执行）；
- 领域层 `domain/puzzle/` 零 Android import，时钟与随机源注入，JVM 可测；
- 所有用户可见字符串走中英双语表；可点元素 ≥ 60dp 并提供 contentDescription，
  每个 gaze/pinch 动作都有键盘/手柄等价通道。
