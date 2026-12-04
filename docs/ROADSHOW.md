# 空间拼图 SpatialPuzzle — 3 分钟路演套件

> 面向 PICO Space Program / Vibe Lab 路演的中文演示手册。所有功能描述均与当前仓库
> 代码一致（v0.1.0，`main` 分支，2026-12-04）；文件引用为仓库相对路径，可直接核对。
> 本套件包含：(1) 0:00–3:00 分镜表；(2) 演示前准备与输入兜底；(3) 官方评分项 →
> 代码/物料证据映射；(4) 10 个评委问答（含局限的诚实回答）；(5) 现场演示清单与
> 无设备兜底帧。
>
> 一句话定位：**把照片拼回房间**——一个零权限、全离线、MIT 开源的 PICO 空间拼图：
> 真实拖拽吸附、内容对位才锁定、双窗图库战绩、中英双语、CC0 音效触觉，MR 房间模式
> 的纯 Kotlin 平面内核已测试、真机 Stage 列为后续包。
>
> 诚实边界：本仓库由多代理工作流在本机完成代码与 JVM 验证（268 个单测全绿、
> vibelab_check FAIL 0），**尚未在 Space Pro 真机执行 30 分钟浸泡与佩戴演示**；
> 真机协议见 [SOAK_CHECKLIST.md](SOAK_CHECKLIST.md)。路演现场以面板双窗完整玩法为准，
> 不演示未交付的 MR Stage。

---

## 1. 三分钟故事板（0:00–3:00）

| 时间 | 段落 | 现场操作 | 评委应看到 | 讲解要点（口播） |
| --- | --- | --- | --- | --- |
| 0:00–0:20 | **钩子** | 头显应用库停在「空间拼图」图标（R1001 三层原创图标）；启动后 W1 暖纸白液态玻璃拼图桌；投屏主窗口 | 蓝色原创齿片 + 松绿对勾图标；W1 1280×860dp 白色玻璃面板、日落群山场景棋盘（棋盘放大居中）、与棋盘相邻的 n 列齿边碎片托盘、底部胶囊「4×4 · 04:12 · 3/16」 | 「拼图是最古老的空间游戏。我们做的是一个为 PICO 空间面板重写的拼图：你自己的照片被切成真实齿边碎片，在房间里拖拽、吸附、对位锁定。它离线、零权限、MIT 开源。」 |
| 0:20–0:45 | **问题与主张** | 镜头切到仓库 `store/poster-2560x1440.jpg` 备用画面或口播；手指向 W1 顶部难度分段 | 3×3 / 4×4 / 5×5 三档；顶部 English/中文切换、图库、设置 | 「同类拼图应用三个通病：广告与内购、素材是第三方 IP 或网图、所谓吸附是相邻自动合并、没有真实对位规则。SpatialPuzzle 用四件事回答：照片四通道本地导入、0.42 格吸附但内容对位才锁定、双窗图库战绩、全链路可审计的开源工程。」 |
| 0:45–1:15 | **节拍 1：选图与导入** | 点右上「图库 / Gallery」（或按 `G`）打开 W2；在「内置图库」选第一张「日落群山」，选 3×3，点「开始拼图」；若彩排预置了用户照片，演示「我的照片」卡片 | W2 760×880dp 独立窗口与 W1 同屏；14 张原创场景图卡片（日落群山、夜城灯火、海港灯塔、林间狐狸、沙漠星夜、星际行星、几何曼陀罗、锦鲤池塘、热气球田野、雪夜小屋、抽象色场、繁花野地、橘猫、小机器人）带每图三难度最佳（如 `3×3 00:09 · 9 步`）；底部难度与蓝色「开始拼图」 | 「14 张内置图全部是我们用仓内 Pillow 脚本 `tools/gen_puzzle_art.py` 固定种子原创绘制的场景插画，每张都画满整个 1536×1536 画布，切到 5×5 每一片都有可辨识内容；早期版本的 CC0 无缝纹理因为切片后内容近似、不好玩，已经整体替换，来源台账保留在 ASSET_CREDITS.md。你也可以用系统照片选择器、SAF、分享或 GazeDrop 把自己的照片导进来——副本只进应用私有目录，Manifest 没有 INTERNET、没有任何运行时权限。」 |
| 1:15–1:55 | **节拍 2：拖拽·吸附·锁定（核心名场面）** | 在 W1 用手柄射线（或凝视捏合）拖一块碎片到对应格位附近松手；再拖一块正确对位的片 | 碎片越过 slop 才抓起；靠近格位 0.42 半径自动吸附；**正确格**出现松绿粗描边 + 对勾角标与 180ms 弹簧金边脉冲；听到 SNAP/LOCK 音效、感到抓取/锁定触觉；错误放置只吸附不锁定 | 「注意规则：吸附不等于拼对。位置靠近会吸住，但只有图像内容对位才逐片锁定，锁定单调不可逆，邻居永远不会自动合并——这是 `SnapMath` 和 `PuzzleEngine` 里被 268 个测试钉死的规则。音效是 8 条 Kenney CC0，触觉是固定预设，hover 扫过不震马达。」 |
| 1:55–2:15 | **节拍 3：辅助与键盘兜底** | 按 `H`（或点提示）展示橙色 3 秒标记；按 `U` 撤销；按 `P` 暂停出现暂停层；用蓝牙键盘方向键移动一块片、Enter 放下 | 提示标记限时消失；撤销栈回退（上限 50）；暂停时计时冻结；焦点环在碎片/按钮间移动 | 「每个凝视捏合动作都有手柄和键盘等价通道：H 提示、U 撤销、P 暂停、R 重开、T 参考图四档、G 图库、Esc 逐层返回。所有热区 ≥60dp 并带语义描述，这是无障碍门禁测试的一部分。」 |
| 2:15–2:38 | **节拍 4：双窗战绩** | 再按 `G` 把 W2 带到台前（或点顶部图库），切「战绩」分段；指卡片上的最佳标记 | W2 与 W1 共享同一控制器与数据仓库；每图每难度最佳用时/最少步数、累计完成、最近 20 局；杀进程续局由原子存档恢复 | 「多窗口是空间应用的基本要求。W1 对局桌和 W2 图库战绩窗是两个稳定 id 的 WindowContainer，幂等同屏；纪录写原子 JSON，主档损坏有 .bak 和隔离恢复，浸泡测试注入过 3 次损坏。」 |
| 2:38–2:52 | **节拍 5：双语与无障碍** | 打开设置子窗，点「English」，界面下一帧变英文；切「深色」主题与「特大」字号；切换触觉开关 | 360dp 设置窗：Language 中文/English、Theme 浅色/深色/高对比、Text size 标准/大/特大、Reduce motion、Sound/Volume/Haptics、齿边与参考图四档、法律文档、清除数据 | 「所有用户可见字符串走中英双语表，缺键直接编译失败；三主题三档字号、减少动效、音量与触觉开关。视觉是暖纸白液态玻璃：1dp 浅描边、半透明棕软阴影、柔和打光，没有黑边。」 |
| 2:52–3:00 | **收尾（完成与开源）** | 若彩排预置了一局接近完成的 3×3，现场锁最后一片 → 完成卡「拼图完成！」+ 新纪录徽章 +「保存完成图」；否则投屏 `store/detail-1.jpg` / `poster-2560x1440.jpg` | 完成卡淡入 + 金边、用时/步数/提示、三个新纪录徽章、保存到系统相册（MediaStore 无需权限）、再拼一张/换图/查看战绩 | 「完成卡可以把整图存进系统相册。代码 MIT 开源，268 个 JVM 测试、spatial-lint strict 零警告、Vibe Lab 校验 FAIL 0。空间拼图，把照片拼回房间。谢谢。」 |

**时间控制**：每个节拍预留 5–10 秒缓冲；超时优先保留 1:15–1:55 的核心拖拽锁定
与 2:15–2:38 的双窗；设置快切可压缩为口播 + `store/detail-3.jpg` /
`store/detail-4.jpg`。若现场无头显或投屏失败，立即切笔记本 `store/` 目录
（poster + detail-1..4 + `store/screens/real-*.png`），并如实说明这些是 Roborazzi
在 JVM 渲染**真实 Compose 界面树**的帧，不是真机照片也不是手绘 mock。

---

## 2. 演示前准备与输入兜底

### 2.1 彩排准备（上台前完成）

1. 在 Space Pro 安装当前 Release（`app/build/outputs/apk/release/app-release-unsigned.apk`，
   或按 README 用 `-Pvibelab.localDebugSigning=true` 出本机签名 Debug）；应用库确认
   出现「空间拼图」与 R1001 三层图标。
2. 完整走一遍首启三步引导（可跳过）；在 W2 选第一张「日落群山」3×3 开始，手动拼到
   约 2–3 片锁定的状态后退出应用——原子存档会保留该局，上台启动即回到可演示的
   中局（胶囊显示真实 `已拼 n/9`）。
3. 彩排制造一条 3×3 完成纪录（或用 3×3 快速通关），让 W2 卡片出现绿色最佳标记与
   完成卡新纪录徽章；正式演示前不要「清除全部数据」，否则最佳标记消失（饱满战绩
   样态也可用 `store/screens/real-gallery-zh.png` 截图补充说明）。
4. 头显系统音量调到可闻；确认 SoundPool 音频资产在包内（`app/src/main/assets/audio/`）；
   若现场无声，检查头显媒体音量与静音开关（播放器全程 try/catch 静默降级，不会崩溃）。
5. 配对蓝牙键盘作为最稳兜底（PICO 设置 → 蓝牙 → 键盘）；提前验证投屏/录屏链路；
   笔记本打开仓库 `store/` 作为画面兜底。
6. 若要演示导入自己的照片，提前在头显相册准备 1–2 张普通照片；Photo Picker 与 SAF
   都是系统面板，不需要授权弹窗。
7. 按 [SOAK_CHECKLIST.md](SOAK_CHECKLIST.md) §2 做至少一轮 5 分钟彩排循环，观察
   两窗开关、拖拽、音效触觉与内存；正式 30 分钟浸泡由使用者在赛前按该清单执行并归档。

### 2.2 主路径：凝视 + 捏合 / 手柄射线

应用所有可点元素都是标准 Compose `clickable` / 按钮（`ui/` 各屏），在 PICO Spatial
宿主中由凝视高亮 + 捏合或手柄射线 + 扳机触发；抓取/吸附/锁定有自定义音效与触觉，
且两 WindowContainer 注入 `ZeroHoverBuzzHapticConfiguration`，射线扫过控件不产生
马达噪音。设置中可关闭提示音/触觉或调音量。

### 2.3 键盘兜底键位（代码中已确认）

| 按键 | 行为 | 代码位置 |
| --- | --- | --- |
| `Tab` / `Shift+Tab` | Compose 焦点环遍历（碎片、分段、开关、按钮；禁用项移出焦点环） | Compose 焦点系统；`ui/BoardKeyRoutingTest.kt` |
| `Enter` / 方向键 | 激活聚焦控件；焦点在棋盘时抓起/放下碎片、方向移动 | `ui/BoardKeyRouting.kt`、`ui/PuzzleDesk.kt` |
| `H` | 提示（橙色标记 3 秒） | `BoardKeyRouting` → `PuzzleController` intent |
| `U` | 撤销（≤50 栈） | `PuzzleEngine` 撤销条目 |
| `P` | 暂停/继续（计时冻结） | `PuzzleClock` 活跃时长模型 |
| `R` | 重开（同种子） | Controller restart |
| `T` | 参考图透明度四档循环 | `PuzzleSettings.ghostOpacity` |
| `G` | 打开/聚焦 W2 图库窗 | `LocalSpatialNavigator` 幂等打开 `puzzle_gallery` |
| `Esc` | 逐层返回：完成卡 → 确认框 → 设置/法律 → 引导 → 图库 → Activity | `OnBackInvokedCallback` + `BackHandler`；`app/BackRoutingTest.kt` |

---

## 3. 官方评分项 → 证据映射（只声明代码中存在的能力）

| 评分项（分值） | 我们的对应实现 | 可核对证据 | 现场状态 |
| --- | --- | --- | --- |
| 创新（25） | 「照片拼回房间」定位；**吸附≠对位、对位才锁定、绝不相邻自动合并**的诚实规则；照片四通道本地导入；MR 平面/坐标纯内核为空间扩展预留；MIT 全链路开源 + 可复现素材管线 | `domain/puzzle/SnapMathTest.kt`、`PuzzleEngineTest.kt`；`mr/*Test.kt`（58 测试）；`tools/gen_puzzle_art.py`、`tools/gen_puzzle_audio.py`；LICENSE | 面板玩法可现场演示；MR 仅内核（Q3） |
| 界面视觉（15） | 暖纸白液态玻璃令牌（浅描边 + 半透明棕软阴影 + 柔光打光），无黑边；原创 R1001 三层图标 + SDF；4 张 2560×1440 详情图 + 宽/方海报；中英真实帧 | `tokens/PuzzleTokens.kt`；`app/src/main/res/drawable/icon_3d_*.png`、`values/drawables_3d.xml`；`store/detail-1..4.jpg`；`tools/make_store_assets.py` | 物料已逐张目检；真机渲染待 SOAK 核对 |
| 交互体验（15） | **两个窗口**（W1 1280×860 + W2 760×880）+ 360dp 设置子窗 + 胶囊 + 三步引导；Canvas 真实拖拽/齿边/弹簧锁定；空间音频 SoundPool 七类 cue；触觉预设；手柄/凝视/键盘等价；≥60dp 热区与语义 | `ui/`（PuzzleDesk/BoardCanvas/GalleryWindow/SettingsSubwindow）；`audio/`、`spatial/`；`SemanticsWiringGateTest`、`BoardKeyRoutingTest`、`WindowIdContractTest`；`store/screens/real-*.png` | 面板交互可演示；空间音频/触觉硬件与手势自然度需真机验收 |
| 功能设计（25） | 3×3/4×4/5×5；种子洗牌；0.42 吸附与对位锁定；计时/步数/提示/撤销/暂停/重开/参考图四档；每图每难度最佳 + 最近 20 局；14 内置图 + 四导入；设置全套；杀进程续局与损坏恢复 | 42 个 JUnit XML、268 用例；`state/SoakSimulationTest.kt`、`PuzzleMonkeyStressTest.kt`；`data/` stores；`docs/SPEC.md` §4–§6 | 全部 JVM 验证；真机 30 分钟协议待执行 |
| 完成度（10） | 完整工程基线（Gradle 8.13/AGP 8.13.2/JDK21/CI 四 job）；268 测试 + 58 Python 测试；spatial-lint strict 0/0；vibelab_check FAIL 0；PRIVACY 中英、README 中英、ROADSHOW、SOAK 清单、ASSET_CREDITS、THIRD_PARTY_NOTICES；Release APK 27.46 MiB、16KB 对齐、仅 arm64-v8a | `.github/workflows/ci.yml`；`docs/`；`PRIVACY.md`；`ASSET_CREDITS.md`；vibelab 检查汇总 `PASS 24 · WARN 1 · FAIL 0` | 代码与物料完成；真机浸泡报告是唯一未闭合项（已给协议） |
| 路演（10） | 本套件：3 分钟分镜、操作手册、键位表、评分映射、10 问、现场清单与截图兜底 | `docs/ROADSHOW.md`（本文件）；`store/` 兜底物料 | 路演由使用者现场执行 |

---

## 4. 评委 10 问（含诚实局限）

**Q1：这是完整可玩的应用，还是只有截图的原型？**
是完整应用。拼图状态机、Canvas 拖拽、持久化、音频触觉、双窗导航都是生产代码；
268 个 JVM 测试覆盖状态机/数据/路由/契约，其中截图测试用 Robolectric + Roborazzi
渲染真实 Compose 树并断言 PNG 尺寸。`store/screens/real-*.png` 是 JVM 渲染的真实
界面帧。局限：构建代理没有头显，真机佩戴与 30 分钟浸泡尚未由我们执行，协议已备好。

**Q2：吸附和锁定的规则到底是什么？会不会碎片自动合并？**
不会自动合并。松手时碎片在 0.42 格半径内吸附到最近格位（`SnapMath`），但吸附只
改变位置；只有碎片图像内容与目标格匹配才触发锁定（松绿描边 + 对勾 + 弹簧金边 +
音效触觉）。锁定单调、不可逆，并清除该片撤销条目；没有任何「相邻即合并」逻辑。
`PuzzleEngineTest`/`SnapMathTest` 与 20 万意图猴子测试验证不变量。

**Q3：评分鼓励 MR 房间模式，你们的 MR 做到什么程度？**
按 SPEC，MVP 第一切片是面板模式；MR 房间模式需要 Space Pro 真机与
`SPATIAL_DATA` 权限。我们交付了 MR 的**纯 Kotlin 内核并带 58 个测试**：平面分类
（桌面/墙、面积门槛与优选）、BoardFrame 右手基向量构造、跟踪丢失/恢复状态机、
射线↔归一化坐标桥，以及从 tracing-table-xr 以 MIT 快照 vendoring 的有界几何。
Stage/SpatialView/散片实体运行时是后续真机包；`vibelab.yaml` 如实只声明
`controller_support`，不声明 mixed_reality。

**Q4：权限和隐私怎么保证？**
面板 Manifest 没有任何真实 `uses-permission`、没有 `INTERNET`；照片走系统
Photo Picker/SAF/分享，完成图走 MediaStore，都是系统授权通路，不需要存储权限。
`ManifestGateTest` 钉死这些断言；`PRIVACY.md` 中英双语逐项对应。应用
`allowBackup=false`，无账号、无统计/广告/崩溃 SDK，数据只在应用私有目录。

**Q5：内置图片和音效有没有版权风险？**
没有第三方游戏/影视 IP。当前 14 张内置图全部是本项目用仓内提交的 Pillow 脚本
`tools/gen_puzzle_art.py` 以固定种子（20261204）确定性绘制的原创场景插画，
MIT 许可，逐图标题/画面/生成函数登记在 `ASSET_CREDITS.md` 与
`app/src/main/assets/legal/credits.md`，`python3 -I tools/build_gallery.py --check`
与 `tools/test_gallery_catalog.py` 校验 id/标题/台账/文件一一对应。首个构建版本
曾打包 10 张 CC0-1.0 纹理（ambientCG 材质 + Kenney 天空盒），因无缝纹理切片后
内容近似不可玩而整体替换；旧 CC0 来源 URL 与许可历史保留在台账中。8 条音效是
Kenney CC0 OGG，完成琶音由 `tools/gen_puzzle_audio.py` 固定种子合成；Noto Sans SC
是 SIL OFL 1.1 且只用于物料脚本不打进 APK。`scripts/check-ip-gate.sh` 扫描产品
代码/资源/商店文案的对标产品名与 IP 词表。

**Q6：多窗口是基本要求，你们的双窗是真的吗？**
是。W1 `MainPlanarWindow`（1280×860dp）与 W2 `puzzle_gallery`（760×880dp）是两个
带稳定 id 的 `WindowContainer`，经 `LocalSpatialNavigator` 幂等打开、可同屏；两者
共享同一个 `PuzzleController` 与数据仓库，W2 选图/纪录与 W1 状态同源。另有 360dp
设置 Subwindow 和底部胶囊。窗口 id 契约有 `WindowIdContractTest`；真机上的窗口
摆放与 Z-order 列入 SOAK 核对项。

**Q7：手势和手柄操作自然吗？键盘兜底是否完整？**
所有动作挂在标准 Compose 点击链上，凝视高亮+捏合与手柄射线+扳机等价；每个
gaze/pinch 动作都有键盘/手柄等价路径（键位表见 §2.3），焦点环与 ≥60dp 热区有
语义/布局测试。触觉用固定预设且可关，hover 不发震动。真机人体工学（捏合稳定性、
射线精度）需要现场核对，这是我们诚实标注的待验收项。

**Q8：准入要求连续 30 分钟无崩溃、卡死、数据丢失，你们怎么证明？**
三层证据：① `SoakSimulationTest` 以固定种子驱动真实 Engine + 真实 Codec/Store
（TemporaryFolder）跑 45 虚拟分钟、1018 意图、8 局三档通关、暂停/撤销/提示/存档
往返/3 次损坏恢复，两遍哈希一致；② `PuzzleMonkeyStressTest` 20 万随机意图无异常、
七项不变量成立；③ `docs/SOAK_CHECKLIST.md` 给出真机 30 分钟六轮脚本、每 5 分钟
内存/帧率/热/存活采集命令、通过判据和「风险→代码位置」审计表。真机报告需使用者
在 Space Pro 执行后归档——我们不伪造真机结果。

**Q9：视觉上为什么坚持白色液态玻璃？有没有黑边？**
赛事视觉规则要求白色液态玻璃、无黑边、有打光。我们的令牌是暖纸白渐变底 + 白色
玻璃卡（1dp 浅描边、半透明棕软阴影、高斯柔光），所有营销图与真实帧都按此合成；
图标与详情图逐张人工目检过裁切/半行文字/黑边并修复过设置帧裁切与英文换行问题。
应用内另提供深色与高对比主题服务无障碍，但商店主视觉是浅色品牌面。

**Q10：为什么用 Flutter/Unity 之外的原生 Spatial Compose？工程可复现吗？**
应用是 Kotlin + Spatial Compose 原生面板，纯 Kotlin 领域内核零 Android import，
时钟/随机源注入，所以状态机和 MR 几何能在 JVM 上跑 261 个测试而不需要头显。
构建完全离线可复现（Gradle wrapper 8.13、版本目录、本机缓存依赖），CI 四 job 覆盖
测试/双 APK、spatial-lint、Python 工具与发布门禁；Vibe Lab 校验器对仓库与 APK 给出
FAIL 0。任何人 clone 后按 README 的 JDK21/Android SDK 说明即可构建。

---

## 5. 现场演示清单（上台前逐项打勾）

**真机主路径（优先）**

- [ ] 应用库启动「空间拼图」，R1001 图标正常显示，冷启动进入 W1（彩排中局或引导）。
- [ ] 跳过/完成三步引导；W1 顶部三档难度、语言、图库、设置可见。
- [ ] `G` 或点图库 → W2 独立窗口同屏；卡片最佳标记真实。
- [ ] 选图 + 3×3 + 开始；若有未完成局弹自动保存确认。
- [ ] 手柄/凝视拖一片：抓起、吸附、对位锁定（绿描边/金边/音效/触觉）。
- [ ] `H` 提示、`U` 撤销、`P` 暂停、方向键 + Enter 移动碎片。
- [ ] `T` 切换参考图四档；设置中切 English 即时生效、切深色/高对比、调字号。
- [ ] 完成一局（3×3 或彩排预置）→ 完成卡/新纪录/保存完成图。
- [ ] W2 战绩页与卡片最佳更新；开关 W2 至少 3 次无异常。
- [ ] 蓝牙键盘在场并配对；Esc/手柄 B 逐层返回正常。
- [ ] 投屏链路与音量正常。

**无设备/故障兜底（笔记本 `store/`）**

- [ ] `store/poster-2560x1440.jpg`（主视觉 + 英文副标题 + 真实对局台）。
- [ ] `store/detail-1.jpg`（中文对局台四特性）、`detail-4.jpg`（英文对局台）。
- [ ] `store/detail-2.jpg`（图库战绩）、`detail-3.jpg`（设置无障碍，完整设置源帧
      `store/screens/real-settings-zh.png` 为 720×3000 全段）。
- [ ] `store/screens/real-desk-zh.png` / `real-desk-en.png`（W1 中英全帧，新居中相邻布局）。
- [ ] `store/screens/real-desk-n3-zh.png` / `real-desk-n5-zh.png`（3×3 / 5×5 布局回归帧）。
- [ ] `store/screens/real-gallery-zh.png` / `real-gallery-en.png`（W2 中英全帧，14 张原创场景）。
- [ ] `store/screens/real-onboarding-zh.png`（引导）、`real-complete-zh.png`（完成卡）、
      `real-crop-zh.png`（裁剪）、`real-capsule-zh.png`（胶囊）。
- [ ] 口述时明确：这些是 Roborazzi/Robolectric 渲染生产 Compose 树的真实帧，
      营销 JPG 由 `tools/make_store_assets.py` 从这些帧合成，脚本在仓内可复跑。

**赛后归档**

- [ ] 按 SOAK_CHECKLIST 完成 30 分钟真机协议，报告落 `docs/soak-spatialpuzzle-<date>.md`。
- [ ] 记录真机发现的任何视觉/交互问题并回仓修复、补测试。
