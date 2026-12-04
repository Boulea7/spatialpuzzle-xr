# SpatialPuzzle 30 分钟头显浸泡与稳定性清单

> 适用版本：SpatialPuzzle 0.1.0（`io.github.boulea7.spatialpuzzle`，
> PICO Space Pro / PICO OS 6 / Android 16 / PICO Spatial SDK 6.3.4，
> minSdk 32 / targetSdk 35，仅 arm64-v8a）。本清单是赛事准入
> 「连续运行 30 分钟无崩溃、卡死、数据丢失」（建造规格 CLONE_SPEC 第 12、13 章）的
> **机主执行手册**，与 `docs/CLONE_SPEC.md` 第 12 章的脚本化方案配套：
> §1–§3 是头显上的人工协议（面板模式本轮即可执行；MR 房间轮标注为
> deferred 真机阶段），§4 是风险到代码位置的审计表，§5 是仓库内确定性
> JVM 浸泡/猴子模拟的真实结果与边界。
>
> 真机报告由用户在 Space Pro 上执行后落到
> `docs/soak-spatialpuzzle-<date>.md`（例如 `docs/soak-spatialpuzzle-2026-12-10.md`）；
> 本文件只描述怎么做、看什么、怎么判，不替代真机记录。Agent 不运行 adb、
> 不安装、不提交真机报告。

## 1. 开始前（3 分钟）

1. 头显电量 ≥ 80% 或接电；确认环境无需网络（应用 Manifest 零
   `uses-permission`、无 INTERNET，离线可用）。
2. 安装当前 debug 或 release 包（release 未签名包需先用团队签名流程或
   `-Pvibelab.localDebugSigning=true` 出可安装包）：
   ```sh
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb shell am start -W -n io.github.boulea7.spatialpuzzle/.platform.PuzzleActivity
   ```
   冷启动到 W1 可交互目标 **≤ 3 s**（`am start -W` 的 TotalTime）。
3. 首次启动核对默认状态：默认内置图 **bricks051（红砖墙纹理）/ 4×4**、
   计时器 **00:00**、底部状态胶囊显示「标准 · 4×4 · 已拼 0/16」；
   首启三步引导可跳过。
4. 电脑端开终端准备采集：
   ```sh
   adb devices
   adb shell pidof io.github.boulea7.spatialpuzzle   # 记录起始 PID
   adb logcat -c
   ```
5. 准备测试素材：内置 14 图可直接用；另准备 1 张正常 JPG/PNG、
   1 张坏 URI/损坏图片（用于四通道与坏 URI 演练），可经系统相册/文件
   选择器或分享入口送达。

## 2. 30 分钟操作脚本（6 轮循环，每 5 分钟一个检查点）

按 SPEC §12 的循环，30 分钟内至少完成 6 轮；面板模式是本轮验收主体，
MR 房间模式（WP9 仅交付纯 Kotlin 平面/Frame/恢复/坐标桥内核与 JVM 测试，
Stage/SpatialView 运行时属 deferred 真机包）在第 6 轮按标注做**内核
逻辑对照**与真机阶段预留。

| 时段 | 轮次 / 主动作 | 必含覆盖与计数 |
| --- | --- | --- |
| 0–5 min | **R1 面板 3×3 完赛**：图库选 bricks051 → 轻松 3×3 → 开始；拖拽/键盘逐片拼完 9 片，经历吸附与对位锁定、完成卡、保存完成图（MediaStore，无权限） | 3×3 正常 COMPLETED ≥ 1；提示用 **3** 次、撤销 **5** 次；参考图四态循环切到三档（淡/中/浓）；暂停 **4** 次（每次停 ≥ 10 s 核对计时冻结）；重开 **2** 次（同种子/换种子各一） |
| 5–10 min | **R2 面板 4×4 长局**：选 nebula（彩色星云）→ 标准 4×4；混合通道操作（手柄射线/凝视捏合为主，键盘 H/U/P/R/T 等价通道各至少一次）；中途暂停累计 ≥ **12** 次 | 4×4 推进到 ≥ 12 片锁定；连拼段听锁定叠音（confirmation + wood）与触觉双脉冲；核对步数/计时/提示数 |
| 10–15 min | **R3 面板 5×5 完赛**：选 wood-rings（暖木年轮）→ 挑战 5×5；25 片逐片拼完，允许用提示/参考；观察 25 片无漏计、无误合并、无相邻连锁 | 5×5 正常 COMPLETED ≥ 1（任务下限 ≥ 8 片锁定为过程检查，目标完赛）；完成琶音 + 完成双触觉；战绩写入 W2 |
| 15–20 min | **R4 图源四通道 + 坏 URI**：W2 图库依次走 Photo Picker、SAF 文件、分享 Intent、GazeDrop 收件箱四通道各导入 1 张；再触发 1 次坏图片/不可读 URI，核对 `image_unreadable` 可执行提示与重试横幅；删除 1 张用户图 | 四通道各 ≥ 1 次成功导入且仅存应用私有目录；坏 URI 不崩溃、有文案；删除后索引与私有副本一致 |
| 20–25 min | **R5 双窗/设置/语言/恢复**：W2 图库战绩窗开关 **≥ 30** 次（核对窗口实体数恒定、W1/W2 状态一致、最佳标记随 R1–R3 刷新）；设置 Subwindow 开关 **≥ 10** 次；语言 中→EN→中 往返 ≥ 2 轮；切主题/字号/减动效/音效音量/触觉开关/齿边/参考透明度；随后 `adb shell am force-stop` 应用 ×2 后冷启动续局 | force-stop 后重进：未完成局按 SPEC 7.3 转暂停态、进度不丢；`run-as io.github.boulea7.spatialpuzzle` 核对 `files/spatialpuzzle/` 下 save/records/gallery-user；用 `run-as` 向 `puzzle-save.json` 注入坏 JSON 验证 .bak 恢复，再主备皆坏验证隔离与新局；W2 records 与完成数核对 |
| 25–30 min | **R6 收尾 + MR 轮（deferred 真机阶段标注）**：回面板再开一局 4×4 做连拼压力（快速连续锁定 ≥ 10 片，核对 SoundPool 12 流不丢拍、不爆音）；按 §3 采集末段指标。MR 房间轮在具备 WP9 之后的 Stage 包与真机时执行：首次进入申请 `com.picovr.permission.SPATIAL_DATA`（授予/拒绝两条路径各一次，拒绝时显示 `perm_spatial_needed` 并可回面板）；桌面 4×4 锚定（`PlaneSelector` 桌面优先）、墙面 3×3 锚定；遮挡/移出平面触发 RECOVERING（300ms stale → 5s 宽限 → TRACKING/FAILED）；Stage 进出 **10** 次核对 AttachmentPanel/Entity/协程/音频句柄不泄漏 | 面板侧 0 崩溃；MR 侧本轮仅记录「WP9 纯内核 JVM 全绿、Stage 未交付」，真机 MR 数据记入后续 `docs/soak-spatialpuzzle-<date>.md` |

操作输入优先级：头显内用凝视+捏合/手柄射线；手柄不便时用蓝牙键盘
（`H` 提示、`U` 撤销、`P`/`Esc` 暂停、`R` 重开、`T` 切参考图、`G` 开图库、
方向键+Enter 键盘放置、`Esc`/手柄 B 逐层返回）。**输入丢失本身就是要记录的
缺陷**，不要因为键盘可用就跳过手柄/凝视路径。

## 3. 每 5 分钟观察与采集

每个检查点（0/5/10/…/30 min）花 30 秒记录下表，并在电脑端执行采集。

### 3.1 头显上用眼睛/手感/耳朵核对

- **卡顿/掉帧**：Canvas 拖拽、锁定金边脉冲/弹簧、完成卡淡入、W2 网格滚动、
  设置 Subwindow 开合是否有可感知停顿；白色液态玻璃面转头时是否闪烁/重影。
- **音频**：连拼 25 片过程中 click/select/drop/confirmation+wood/switch/
  完成琶音是否丢拍、叠音、爆音；30 分钟后 SoundPool 是否变哑；音量与
  「提示音」开关是否即时生效。
- **触觉**：抓起 14/220/14、吸附 45/180/18、锁定 60/160/22、完成双脉冲
  90ms 是否按设置开关生效；视线扫过控件应**零震动**（Zero Hover Buzz）。
- **输入**：凝视高亮稳定、捏合/扳机偶发无响应、射线焦点丢失、键盘按键被吞、
  同一按钮需点两次。
- **发热/体感**：机身/镜片温度是否明显烫手；是否降频导致动画变慢；
  白色主题长时间阅读的眼干/眩晕主诉。
- **数据一致**：计时/步数/锁定数与画面一致；W2 最佳纪录/完成数随通关刷新；
  force-stop 与损坏注入后恢复行为符合 §2 R5。

### 3.2 adb 采集命令（包名 `io.github.boulea7.spatialpuzzle`）

```sh
# 每 5 分钟一次：PSS 总内存（关注末 10 分钟均值较第 5–10 分钟增长 < 20%）
adb shell dumpsys meminfo io.github.boulea7.spatialpuzzle | grep -E "TOTAL PSS|TOTAL RSS|Java Heap|Native Heap|Graphics"

# 帧率 / 卡顿（开始时 reset，分段结束导出）
adb shell dumpsys gfxinfo io.github.boulea7.spatialpuzzle reset
# ...操作一个分段后：
adb shell dumpsys gfxinfo io.github.boulea7.spatialpuzzle | grep -E "Total frames|Janky frames|50th|90th|95th|99th"

# 热状态与 thermal zone 温度（末 10 分钟应趋平，无 THROTTLING/SEVERE/CRITICAL）
adb shell dumpsys thermalservice | grep -E "mStatus|ThermalStatus|THROTTL" | head
adb shell 'for z in /sys/class/thermal/thermal_zone*; do echo "$z $(cat $z/type 2>/dev/null) $(cat $z/temp 2>/dev/null)"; done'

# 进程存活 / PID 不变（PID 变化说明中途重启过）
adb shell pidof io.github.boulea7.spatialpuzzle

# 崩溃 / ANR / 致命异常 / MR 与音频日志（每个检查点后回看）
adb logcat -d | grep -E "FATAL EXCEPTION|ANR in io.github.boulea7.spatialpuzzle|E AndroidRuntime|PlaneTracking|SpatialView|SoundPool|PuzzleSoundPlayer|PlaneRecovery" | tail -120

# 数据文件与损坏恢复产物（debug 包可 run-as）
adb shell run-as io.github.boulea7.spatialpuzzle ls -l files/spatialpuzzle/
adb shell run-as io.github.boulea7.spatialpuzzle ls -l files/spatialpuzzle/ | grep corrupt

# 窗口/Activity 实体数（W2 开关 30 次、Stage 进出 10 次前后对比）
adb shell dumpsys window | grep -E "io.github.boulea7.spatialpuzzle|puzzle_gallery|MainPlanarWindow"
adb shell dumpsys activity activities | grep -E "io.github.boulea7.spatialpuzzle"

# 句柄数（音频/文件/窗口泄漏辅助）
adb shell run-as io.github.boulea7.spatialpuzzle ls /proc/$(adb shell pidof io.github.boulea7.spatialpuzzle)/fd 2>/dev/null | wc -l
```

> `run-as` 在 release 不可调试包上可能被拒；内存/帧率/日志采集不需要可调试。
> 损坏注入只在 debug 包或测试设备上做，注入后按 §2 R5 核对恢复链。

### 3.3 通过 / 不通过判据

**通过（全部满足才可写真机报告并进入提交收口）：**

1. 30 分钟 **0 崩溃、0 ANR、0 卡死**；除 §2 R5 的两次 force-stop 演练外
   PID 全程不变；logcat 无 FATAL/ANR。
2. 冷启动到 W1 可交互 ≤ 3 s，默认 bricks051/4×4/00:00/胶囊正确。
3. 6 轮脚本计数达标：3×3 完赛、4×4 暂停 ≥12、5×5 完赛（≥25 片锁定路径
   无漏计/误合并）；提示 3/撤销 5/参考三档/暂停 4/重开 2 在 R1 覆盖；
   四图源通道 + 坏 URI；W2 开关 ≥30、设置 ≥10、语言往返。
4. 数据：force-stop ×2 续局不丢进度；主档损坏走 .bak 恢复、主备皆坏隔离
   开新局；records 与 W2 一致且 ≤500 条、recent ≤20。
5. 内存：`TOTAL PSS` 第 5 分钟后进入稳态，**末 10 分钟均值较第 5–10 分钟
   增长 < 20%**，无单调线性爬升；面板 PSS 目标 ≤ 400 MB、红线 800 MB。
6. 帧：面板交互稳态 App 帧 ≥ 80 fps，拖拽/连拼段 90 百分位帧 ≤ 11.1 ms、
   Janky < 5%（SPEC §10）。
7. 热：无 `THERMAL_THROTTLING/SEVERE/CRITICAL`，thermal_zone 末 10 分钟趋平，
   无烫感/眩晕主诉。
8. 音频/触觉：25 片连拼音效不丢拍、SoundPool 流不耗尽（maxStreams=12）、
   触觉只在刻意提交点触发；W2 开关 30 次窗口实体恒定。
9. 代码侧门禁全绿：`./gradlew --offline clean testDebugUnitTest assembleDebug
   assembleRelease`、spatial-lint strict 0、check-ip-gate / zero-leak-audit /
   verify-licenses 退出 0、`build_gallery.py --check`、tools 单测、
   vibelab_check `FAIL 0`；§5 的 JVM 模拟与 20 万猴子全绿。

**不通过（任一即失败，修后重跑完整 30 分钟）：** 任何 FATAL/ANR/非演练重启；
内存单调泄漏伴随卡顿或系统杀进程；界面半切/重叠阻断操作；数据丢失或存档
损坏未进入恢复态；音频资源泄漏导致无声/爆音；明显过热降频；25 片出现漏计
或相邻误合并；W2/设置反复开关后窗口或句柄增长。

## 4. 30 分钟风险 → 代码位置审计表

审计范围：`app/src/main/kotlin/io/github/boulea7/spatialpuzzle/`
（app / domain / data / ui / i18n / tokens / platform / audio / spatial / mr）。
结论分「结构/测试已覆盖」「真机 soak 观察项」。

| 风险类别 | 代码位置 | 现状与防护 | 30 分钟关注点 |
| --- | --- | --- | --- |
| 状态机计数/合并错误 | `domain/puzzle/PuzzleEngine.kt`、`PuzzleModels.kt`、`SnapMath.kt`；`state/SoakSimulationTest.kt`、`state/PuzzleMonkeyStressTest.kt`、`sim/PuzzleSimulator.kt` | 纯 reducer + 注入时钟；吸附≠锁定、锁定单调清撤销条目、无相邻合并路径；261 个 JVM 测试含 45 分钟种子浸泡（1018 意图/8 局/配额）与 20 万随机意图猴子（不变量逐意图） | 真机连拼 25 片的 locked/moves/进度与画面一致；快速连点无跳片/负计数 |
| 计时/暂停缺口 | `domain/puzzle/PuzzleClock.kt`（时间戳模型）、`PuzzleEngine.reducePause/Resume`、`app/PuzzleController.kt`（currentElapsedMs/250ms tick） | Pause 结算活跃区间、Resume 重置锚点；Soak 每意图校验 PAUSED 期间 elapsed 不增；`PuzzleClockTest` 端点 | 暂停 12+ 次后计时不跳变；force-stop 续局转 PAUSED 且离线时间不计 |
| 持久化线程/损坏恢复 | `data/AtomicJsonStore.kt`（tmp+fsync+旧主→.bak+原子 rename+隔离）、`data/PuzzleSaveStore.kt`（主→bak→quarantine 链）、`data/PuzzleRecordsStore.kt`（500 上限/坏条跳过）、`app/PuzzleController.kt`（500ms 合并写 + onStopped flushNow 2s 超时 + 单线程 IO） | Soak 9 次 encode→decode→Store 往返相等、3 次损坏注入（bak 恢复 ×2、主备皆坏隔离 ×1）；`PuzzleSaveStoreTest`/`PuzzleRecordsStoreTest` 覆盖 | force-stop ×2 不丢局；run-as 注入坏 JSON 后恢复提示与文件行为；logcat 无写盘异常 |
| 音频句柄/丢拍 | `audio/PuzzleSoundPlayer.kt`（SoundPool maxStreams=12、USAGE_ASSISTANCE_SONIFICATION、AFD 预加载 9 资产、全 try/catch、close 释放）、`audio/AudioCueMapping.kt`、`audio/SoundPuzzlePort.kt` | 应用级单播放器；LOCK 双层；开关/音量实时读 SettingsStore；资产头与台账由 `AssetLedgerTest` 钉死；加载失败静默降级 | 25 片连拼不丢拍/不耗尽流；30 分钟后不哑；`SoundPool` 日志无错误；fd 不增长 |
| 触觉运行时 | `spatial/SpatialHapticFeedback.kt`（ZeroHoverBuzz 配置 + 预设钳制 + lock/complete 双脉冲 Handler 90ms）、`spatial/HapticPuzzlePort.kt`（settings.hapticsEnabled + try/catch + compose attach）、`app/SpatialPuzzleApp.kt`（两 WindowContainer 注入 LocalControllerHapticConfiguration） | 纯预设参数由 `PuzzleHapticPresetsTest` 覆盖；平台调用全部 try/catch；截图测试用 Fake 端口不触 SDK | 真机脉冲强度/时长 Day9 核对回写；视线 hover 零震动；开关即时生效；无触觉相关崩溃 |
| MR 平面/恢复/坐标 | `mr/PlaneCandidate.kt`（分类/打分/选择）、`mr/BoardFrameFactory.kt`（正交右手基/1mm 抬升）、`mr/PlaneRecovery.kt`（300ms/5000ms/3500ms 状态机）、`mr/MrCoordinateBridge.kt`（vendored 有界求交+SnapMath）、`mr/vendored/**`（tracing-table SHA 6223af3 快照） | 8 个 MR 测试类 58 个用例全绿（含 vendored 13 用例、往返 <1e-6、平行 null、超时转换）；**无 Stage/SpatialView 运行时代码** | MR 轮为 deferred 真机阶段：SPATIAL_DATA 授予/拒绝、桌面 4×4/墙面 3×3、RECOVERING、Stage 进出 10 的实体/协程/面板数 |
| 双窗口/组合泄漏 | `app/SpatialPuzzleApp.kt`（W1 DefaultWindowContainer + W2 `puzzle_gallery` 稳定 id 幂等打开）、`ui/GalleryWindow.kt`、`ui/SettingsSubwindow.kt` | 窗口 id 契约测试 `WindowIdContractTest`；截图测试渲染真实 Compose 树；控制器进程单例 | W2 开关 30 次 WindowContainer/Activity 数恒定；设置 Subwindow 开关 10 次无重组异常 |
| 位图/图片管线 | `data/ImagePipeline.kt`、`data/ImageDecodeMath.kt`、`data/GalleryRepository.kt`、`ui/PiecePainter.kt`/`PieceArt.kt` | 自写解码/裁剪/缓存，无 Coil/Glide；导入图复制私有目录；切片缓存目录可清；`ImageDecodeMathTest`/`CropGeometryTest` 覆盖 | 四通道导入与坏 URI 后 PSS Graphics 不单调爬升；切换对局 recycle；私有数据 ≤60MB |
| 无界列表/历史 | `data/PuzzleRecordsStore.kt`（500 截断）、`domain/records/BestStats.kt`（recent 20）、`domain/puzzle/PuzzleEngine.kt`（undo ≤50）、`app/PuzzleController.kt`（galleryUser 索引） | Soak 每意图断言 undo≤50、pieces≤25、records≤500、recent≤20、托盘槽位唯一；猴子 maxUndo=9/maxLocked=4 | 长局+多局后 JSON 大小与 meminfo 合理；W2 最近对局只显 20 |
| 权限/网络/IP 红线 | `app/src/main/AndroidManifest.xml`（零真实 uses-permission、allowBackup=false）、`scripts/check-ip-gate.sh`、`scripts/verify-licenses.sh`、`tools/vibelab_check.py` | `ManifestGateTest` 解析源/合并 Manifest（合并产物 0 uses-permission）；IP 门禁扫描 app/store/根物料；许可门禁禁网络库与 copyleft | 真机 `dumpsys package` 核对 requested permissions 为空；logcat 无网络尝试 |

## 5. 自动化浸泡 / 猴子模拟结果（JVM，确定性）

测试：

- `app/src/test/kotlin/io/github/boulea7/spatialpuzzle/state/SoakSimulationTest.kt`
  （`fortyFiveMinuteSeededSoakStaysConsistentBoundedAndRoundTrips`）
- `app/src/test/kotlin/io/github/boulea7/spatialpuzzle/state/PuzzleMonkeyStressTest.kt`
  （`twoHundredThousandSeededRandomIntentsStayConsistent`）
- 驱动辅助：`app/src/test/kotlin/io/github/boulea7/spatialpuzzle/sim/PuzzleSimulator.kt`
  （`SimClock` / `AutoPlayer` / `SoakReport`）、`sim/PuzzleMonkey.kt`、
  `sim/PuzzleInvariants.kt`（不进 APK）。

运行：

```sh
JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew --offline :app:testDebugUnitTest \
    --tests "io.github.boulea7.spatialpuzzle.state.SoakSimulationTest" \
    --tests "io.github.boulea7.spatialpuzzle.state.PuzzleMonkeyStressTest"
```

2026-12-04 本机（Temurin 21.0.13，macOS）实跑真实输出（JUnit XML
`<system-out>` 原文）：

```text
SOAK_SUMMARY seed=20261204 simMinutes=45 elapsedSimMs=2704132 intents=1018 macros=446 gamesStarted=24 completed=8 completedByN={3=4, 4=2, 5=2} restarts=15 pausePairs=34 undos=22 hints=43 roundTrips=9 corruptions=3 recovery=[LOADED_MAIN, LOADED_MAIN, RESTORED_FROM_BACKUP, LOADED_MAIN, LOADED_MAIN, RESTORED_FROM_BACKUP, LOADED_MAIN, LOADED_MAIN, LOADED_MAIN, RESET_CORRUPT, LOADED_MAIN, LOADED_MAIN] recordsMax=8 undoMax=1 settingsChanges=29 hash=-2089233744 runWallMs=70 testWallMs=106
MONKEY_SUMMARY seed=20261204 intents=200000 rebuilds=117 completions=0 maxLocked=4 maxUndo=9 finalPhase=READY hash=-1152862920 wallMs=524
```

配额与断言对照（全部通过）：

- 虚拟时长 2,704,132 ms ≥ 45 分钟（2,700,000 ms，强于 SPEC 1800 s）；
  意图 1018（契约带 700–1400）；两遍同种子 `intentSummary` 与
  `finalHash=-2089233744` 完全一致（确定性）；整个测试方法两遍墙钟 106 ms
  （上限 60,000 ms）。
- 完成 8 局，`completedByN={3=4,4=2,5=2}`：3/4/5 各 ≥1 正常 COMPLETED；
  Restart 打断 15 次（n 轮转 + 显式种子重建）；暂停/恢复对 34（≥30）；
  有效撤销 22（≥20）；有效提示 43（≥10）；存档往返 9（≥5，encode→decode
  DTO 相等 + 真实 Store save→load 相等）；损坏注入 3（≥3），恢复链含
  `RESTORED_FROM_BACKUP` ×2 与 `RESET_CORRUPT` ×1。
- 每意图后七不变量（片数/ id 唯一、target 双射、locked 派生、COMPLETED iff
  全锁、集合有界、提示单标记、抓取态合法）+ 跨意图（locked 单调、moves
  单调、单意图至多改一片 placement、PAUSED 期间 elapsed 不增）全部成立；
  峰值 undo=1（上限 50）、records=8（上限 500）、recent 截断 20。
- 猴子 200,000 意图（含 117 次随机 n 重建、极端坐标、全部控制意图）
  0 异常、0 不变量破坏，墙钟 524 ms（上限 120,000 ms）；峰值 locked=4、
  undo=9。
- 同期全量 JVM 测试计数以最终 `clean testDebugUnitTest` 的
  `app/build/test-results/testDebugUnitTest/*.xml` 统计为准（见提交说明与
  `vibelab.yaml` version.notes）。

**模拟能证明**：状态机在 45 虚拟分钟、1018 个种子意图、8 局通关（三档
网格）、34 暂停对、22 撤销、43 提示、9 次持久化往返与 3 次损坏恢复下不抛
异常、不变量不破坏、有界结构不增长、序列化/恢复一致、同种子可复现；
20 万随机意图下 reducer 健壮。

**模拟不能证明（必须靠 §1–§3 真机协议）**：真实 Compose/Spatial 重组与
Skia 光栅化帧时间、PICO 窗口/AttachmentPanel/PlaneTracking 与 SoundPool/
触觉运行时的句柄生命周期、线程调度与 IO 时序、PSS/温控/降频、凝视+捏合与
手柄/键盘真实输入链路、Photo Picker/SAF 与真机文件系统、MR 平面检测与
RECOVERING 的真机行为。因此本清单的真机 30 分钟记录仍是赛事准入必需交付物，
JVM 模拟是其可重复的代码侧前置门禁，不替代真机 soak。
