# 空间拼图 SpatialPuzzle 隐私政策 · Privacy Policy

- 版本 / Version：v0.1.0
- 生效日期 / Effective date：2026-12-04
- 发行主体 / Publisher：Boulea7（GitHub 账号 [Boulea7](https://github.com/Boulea7)，开源项目作者）
- 应用 / App：空间拼图 SpatialPuzzle，包名 / package `io.github.boulea7.spatialpuzzle`
- 仓库 / Repository：<https://github.com/Boulea7/spatialpuzzle-xr>（MIT 许可证，代码与脚本可审计）
- 联系方式 / Contact：GitHub Issues <https://github.com/Boulea7/spatialpuzzle-xr/issues>

本政策说明「空间拼图 SpatialPuzzle」如何处理你的数据。本应用是一款**离线可用、无账号、
无数据收集**的 PICO 空间拼图游戏。面板模式（v0.1.0 已交付的全部功能）的
AndroidManifest 不声明任何 `uses-permission`，也没有 `INTERNET` 权限。

This policy explains how SpatialPuzzle (`io.github.boulea7.spatialpuzzle`) handles
your data. The app is an **offline, account-free, data-collection-free** PICO spatial
jigsaw game. The shipped panel-mode build (all features in v0.1.0) declares no
`uses-permission` and no `INTERNET` permission in its AndroidManifest.

---

## 中文

### 1. 核心承诺

1. **无网络访问**：面板模式构建不声明 `android.permission.INTERNET`，应用代码中没有
   HTTP 客户端、Socket、WebView 网络加载或任何网络请求；不包含网络库、统计 SDK、
   广告 SDK 或崩溃上报 SDK。合并后的 Manifest 中不存在 `INTERNET`，应用在系统层面
   即无法访问网络。
2. **无账号、无登录、无云端同步**：不注册账号，不上传任何对局、图片、战绩或设置数据。
3. **图片完全由你决定且只留在本机**：你选择的照片经系统照片选择器（Photo Picker）、
   SAF 文件选择器或系统分享（`ACTION_SEND image/*`）进入应用后，仅复制到应用私有目录
   `files/spatialpuzzle/images/<imageId>/source.jpg`；解码、裁剪、切片、拼图全部在本机
   完成。GazeDrop 收件箱通道读取的也是你放入应用私有收件目录的文件。
4. **面板模式零运行时权限**：照片选择器、SAF 与完成图保存（MediaStore 写入
   `Pictures/SpatialPuzzle/`）都是系统授权通路，不需要存储权限；Manifest 中唯一出现的
   `uses-permission` 条目是 AndroidX 自动生成的
   `io.github.boulea7.spatialpuzzle.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
   （应用内部组件使用的签名级权限），并通过 `tools:node="remove"` 从合并 Manifest
   移除冗余节点；`ManifestGateTest` 对零权限与 R1001 图标元数据做了断言。
5. **不读取眼动或手部关节数据**：面板交互走系统凝视 hover + 捏合与手柄/键盘输入链，
   应用不声明、不申请眼动/手部追踪权限，也不读取眼动或手部关节数据。
6. **开源可审计**：产品代码、图片生成脚本、截图测试与门禁脚本均在公开仓库中，
   许可证为 MIT。

### 2. 我们处理的数据项与用途

| 数据项 | 存放位置 | 用途 | 是否离开设备 |
| --- | --- | --- | --- |
| 你选择的图片（导入副本） | 应用私有目录 `files/spatialpuzzle/images/<imageId>/source.jpg` | 作为拼图素材；解码、裁剪、切片均在本机完成 | 否 |
| 当前对局状态（片位、计时、步数、提示、撤销栈、种子） | `files/spatialpuzzle/puzzle-save.json`（临时文件 + fsync + 原子 rename，保留 `.bak` 与损坏隔离） | 续局与异常退出恢复 | 否 |
| 最佳纪录与最近对局 | `files/spatialpuzzle/puzzle-records.json`（上限 500 条，坏条跳过） | 图库/战绩窗口展示按图片、按难度的最佳用时与最少步数、最近 20 局 | 否 |
| 你的偏好（语言、主题、字号、减动效、音量、音效/触觉开关、齿边与参考图透明度） | SharedPreferences `spatialpuzzle_settings` | 即时应用你的设置 | 否 |
| 切片位图缓存 | `files/spatialpuzzle/cache/` | 加快重开；可随时清除 | 否 |
| 完成图（仅当你主动点“保存完成图”） | 系统相册 `Pictures/SpatialPuzzle/`（MediaStore） | 你主动导出的完成图片 | 写入系统媒体库，由系统相册管理 |

内置图片库随 APK 分发：10 张为 CC0-1.0 外部纹理/场景（来源与许可见
[ASSET_CREDITS.md](ASSET_CREDITS.md)），4 张为本项目用 `tools/gen_puzzle_art.py`
（Pillow）原创生成；音频为 8 条 Kenney CC0 OGG 与 1 条脚本合成琶音
（见 [ASSET_CREDITS.md](ASSET_CREDITS.md) / [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)）。
内置素材不涉及你的个人数据。

### 3. 权限逐项说明

| 权限 / 能力 | 是否声明 | 说明 |
| --- | --- | --- |
| `android.permission.INTERNET` | 否 | 应用完全离线，合并 Manifest 中不存在该权限。 |
| 存储全量权限（`READ/WRITE_EXTERNAL_STORAGE` 等） | 否 | 照片经 Photo Picker / SAF 授权访问；完成图经 MediaStore 写入，均无需存储权限。 |
| 相机 `CAMERA`、麦克风 `RECORD_AUDIO` | 否 | 不拍照、不录音；图片只来自系统选择器/文件/分享/收件箱。 |
| 眼动 / 手部关节追踪权限 | 否 | 面板交互使用系统凝视高亮 + 捏合与手柄/键盘输入，不读取眼动或手部关节数据。 |
| `com.picovr.permission.SPATIAL_DATA` | 面板切片否；MR 房间模式包将在进入 MR 模式时**运行时申请** | 仅用于识别真实桌面/墙面平面与头姿以锚定 MR 棋盘（纯 Kotlin 平面/坐标内核已随 v0.1.0 测试，真机 Stage 运行时为后续包）；拒绝后 MR 入口给出说明并回退完整可用的面板模式。本政策随 MR 包发布时更新。 |
| `<uses-feature android:name="android.hardware.vr.headtracking" required="false"/>` | 是（非权限） | 声明可在 PICO 头显运行；普通 Android 设备也可安装用于面板测试。 |

应用设置 `android:allowBackup="false"`，数据不进入系统云备份。

### 4. 第三方共享与 SDK

- 本应用**不向任何第三方共享、出售或上传你的数据**；不存在任何数据离开设备的通道。
- 构建依赖的 PICO Spatial SDK（`com.pico.spatial:*:6.3.4`，PICO 开发者平台协议下的
  SDK）与 AndroidX / Kotlin 是平台与基础库，在你的设备上由系统与应用进程本地使用；
  本应用不通过它们发送你的个人内容。PICO 平台自身的系统服务行为遵循 PICO 隐私政策。
- 字体 Noto Sans SC（SIL OFL 1.1）仅用于仓库物料生成脚本，不打进 APK；
  随包 CC0 素材不涉及数据收集。
- 应用内法律文档（隐私政策、MIT 许可证、素材台账、第三方声明）为本地文本，
  不发起网络请求。

### 5. 你的查询、删除与撤回途径

- **应用内清除**：设置 → 数据 →「清除全部数据」（二次确认后逐文件删除
  `spatialpuzzle/` 下的存档、战绩、用户图片索引与导入图，保留你的设置）。
- **系统层面**：在系统设置中卸载本应用，将删除应用私有目录内的全部数据；
  已主动保存到系统相册 `Pictures/SpatialPuzzle/` 的完成图需在系统相册中自行删除。
- **权限撤回**：面板模式不申请运行时权限；未来 MR 模式的空间数据权限可在系统设置中
  随时撤回，撤回后面板模式功能不受影响。
- **联系与反馈**：通过 GitHub Issues
  <https://github.com/Boulea7/spatialpuzzle-xr/issues> 联系作者；提交 Issue 时请勿
  附上密码、令牌或个人敏感信息。

### 6. 未成年人保护

本应用是通用拼图游戏，没有社区、聊天、UGC 公开发布、账号或支付功能，不针对未成年人
收集任何信息；内置图片为原创/CC0 纹理与场景，不含不适宜内容。

### 7. 政策更新

本政策可能随功能包更新（例如 MR 房间模式引入 `SPATIAL_DATA` 运行时权限）；更新后会在
仓库与商店页面公布新版本与生效日期。

---

## English

### 1. Core commitments

1. **No network access.** The panel build does not declare `android.permission.INTERNET`;
   the app contains no HTTP client, socket, WebView network loading or any network call,
   and ships no networking, analytics, advertising or crash-reporting SDK. The merged
   manifest contains no `INTERNET` permission, so the app cannot reach the network at the
   system level.
2. **No account, login or cloud sync.** No registration; no puzzle, image, record or
   settings data is uploaded anywhere.
3. **Your photos stay on your device and are yours to choose.** Photos you pick through
   the system Photo Picker, the SAF file picker or the system share sheet
   (`ACTION_SEND image/*`) are copied only into the app-private directory
   `files/spatialpuzzle/images/<imageId>/source.jpg`. Decoding, cropping, slicing and
   puzzle logic all run on-device. The GazeDrop inbox channel only reads files you place
   in the app-private inbox.
4. **Zero runtime permissions in panel mode.** Photo Picker, SAF and completion-image
   saving (MediaStore into `Pictures/SpatialPuzzle/`) are system-granted paths and need no
   storage permission. The only `uses-permission` entry in the manifest is the signature
   permission `io.github.boulea7.spatialpuzzle.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
   auto-generated by AndroidX (the redundant merged node is removed with
   `tools:node="remove"`); `ManifestGateTest` asserts the zero-permission manifest and the
   R1001 icon metadata.
5. **No eye/hand tracking data.** Panel interaction uses the system gaze hover plus pinch
   and the controller/keyboard input chain; the app does not declare or request eye-tracking
   or hand-joint permissions and does not read eye or hand-joint data.
6. **Open and auditable.** Product code, image-generation scripts, screenshot tests and
   gate scripts are public in the repository under the MIT License.

### 2. Data items and purpose

| Data item | Location | Purpose | Leaves device? |
| --- | --- | --- | --- |
| Imported copies of your chosen photos | App-private `files/spatialpuzzle/images/<imageId>/source.jpg` | Puzzle material; decode/crop/slice on-device | No |
| Current game state (piece positions, clock, moves, hints, undo stack, seed) | `files/spatialpuzzle/puzzle-save.json` (temp file + fsync + atomic rename, `.bak` and corruption quarantine) | Resume and recovery after exit/crash | No |
| Best records and recent games | `files/spatialpuzzle/puzzle-records.json` (cap 500, bad entries skipped) | Per-picture/per-difficulty best time and fewest moves, recent 20 games in the gallery/records window | No |
| Preferences (language, theme, text scale, reduce motion, volume, sound/haptic toggles, edge style, reference opacity) | SharedPreferences `spatialpuzzle_settings` | Apply settings immediately | No |
| Slice bitmap cache | `files/spatialpuzzle/cache/` | Faster restart; clearable | No |
| Completed picture (only when you tap “Save completed image”) | System gallery `Pictures/SpatialPuzzle/` via MediaStore | Your explicitly exported finished image | Written to the system media library, managed by the system gallery |

The built-in library ships inside the APK: 10 CC0-1.0 textures/scenes (sources and
licenses in [ASSET_CREDITS.md](ASSET_CREDITS.md)) and 4 original images generated by
`tools/gen_puzzle_art.py` (Pillow); audio is 8 Kenney CC0 OGG cues plus one script-synthesized
arpeggio (see [ASSET_CREDITS.md](ASSET_CREDITS.md) and
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)). Built-in assets contain no personal data.

### 3. Permissions

| Permission / capability | Declared? | Notes |
| --- | --- | --- |
| `android.permission.INTERNET` | No | Fully offline; absent from the merged manifest. |
| Full storage permissions (`READ/WRITE_EXTERNAL_STORAGE`, etc.) | No | Photos use Photo Picker / SAF grants; completed images use MediaStore; no storage permission needed. |
| `CAMERA`, `RECORD_AUDIO` | No | No photos taken, no audio recorded; images only come from picker/files/share/inbox. |
| Eye / hand-joint tracking permissions | No | Panel input uses system gaze highlight + pinch and controller/keyboard; no eye or hand-joint data is read. |
| `com.picovr.permission.SPATIAL_DATA` | No in panel slice; the future MR room package will request it at runtime when entering MR mode | Used only to identify real desk/wall planes and head pose to anchor the MR board (the pure-Kotlin plane/coordinate kernel ships and is tested in v0.1.0; the real-headset Stage runtime is a later package). Denial shows an MR explanation and falls back to the fully working panel mode. This policy will be updated with the MR package. |
| `<uses-feature android:name="android.hardware.vr.headtracking" required="false"/>` | Yes (not a permission) | Declares PICO headset support; the app also installs on ordinary Android devices for panel testing. |

`android:allowBackup="false"` means app data is not included in system cloud backups.

### 4. Third parties and SDKs

- We do **not** share, sell or upload your data to any third party; no data leaves the
  device through any channel.
- The PICO Spatial SDK (`com.pico.spatial:*:6.3.4`, under the PICO Developer Platform
  agreement) and AndroidX/Kotlin are platform and base libraries used locally by the
  system and the app process; the app does not send your personal content through them.
  PICO platform system services are governed by PICO's own privacy policy.
- The Noto Sans SC font (SIL OFL 1.1) is used only by repository asset scripts and is not
  packaged into the APK; bundled CC0 assets involve no data collection.
- In-app legal documents (privacy policy, MIT license, asset ledger, third-party notices)
  are local text and make no network requests.

### 5. Your choices, deletion and withdrawal

- **In-app clearing**: Settings → Data → “Clear all data” (after a confirmation dialog,
  it deletes saves, records, user-image index and imported images under `spatialpuzzle/`;
  your settings are kept).
- **System level**: Uninstalling the app removes all data in the app-private directory;
  completed images you explicitly saved to `Pictures/SpatialPuzzle/` must be deleted in the
  system gallery yourself.
- **Permission withdrawal**: panel mode requests no runtime permissions; the future MR
  spatial-data permission can be revoked in system settings at any time without affecting
  panel mode.
- **Contact**: use GitHub Issues <https://github.com/Boulea7/spatialpuzzle-xr/issues>.
  Please do not include passwords, tokens or other sensitive personal information in issues.

### 6. Children

SpatialPuzzle is a general puzzle game with no community, chat, public UGC publishing,
accounts or payments, and it does not collect information from children. Built-in artwork
is original or CC0 textures/scenes with no unsuitable content.

### 7. Policy updates

This policy may be updated with feature packages (for example the MR room mode introducing
the runtime `SPATIAL_DATA` permission); new versions and effective dates will be published
in the repository and on the store page.
