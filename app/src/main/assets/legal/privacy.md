# 空间拼图 SpatialPuzzle 隐私政策

- 版本：v0.1.0
- 生效日期：2026-12-04
- 发行主体：Boulea7（GitHub 账号 Boulea7，开源项目作者）
- 联系方式：GitHub Issues https://github.com/Boulea7/spatialpuzzle-xr/issues
- 隐私政策网址：https://github.com/Boulea7/spatialpuzzle-xr/blob/main/PRIVACY.md

本政策说明「空间拼图 SpatialPuzzle」（包名 `io.github.boulea7.spatialpuzzle`，
以下简称“本应用”）如何处理你的数据。本应用是一款**离线可用、无账号、无数据收集**
的 PICO 空间拼图游戏，代码以 MIT 许可证开源，可自行审计。

## 1. 核心承诺

1. **无网络访问**：面板模式构建不声明 `INTERNET` 权限，应用本身不发起任何网络请求；
   不包含网络库、统计 SDK、广告 SDK 或崩溃上报 SDK。
2. **无账号、无登录、无云端同步**：不注册账号，不上传任何对局、图片或战绩数据。
3. **图片完全由你决定且只留在本机**：你选择的照片经系统照片选择器（Photo Picker）、
   SAF 文件选择器或系统分享进入应用后，仅复制到应用私有目录
   `files/spatialpuzzle/images/`，不会离开你的设备。
4. **面板模式零权限**：当前面板切片的 AndroidManifest 不声明任何 `uses-permission`；
   照片选择器、SAF 与完成图保存（MediaStore）都是系统授权通路，不需要存储权限。
5. **开源可审计**：产品代码、生成脚本与门禁脚本均在公开仓库中。

## 2. 我们处理的数据项与用途

| 数据项 | 存放位置 | 用途 | 是否离开设备 |
| --- | --- | --- | --- |
| 你选择的图片（导入副本） | 应用私有目录 `files/spatialpuzzle/images/<imageId>/source.jpg` | 作为拼图素材；解码、裁剪、切片均在本机完成 | 否 |
| 当前对局状态（片位、计时、步数、提示、撤销栈、种子） | `files/spatialpuzzle/puzzle-save.json`（原子写 + `.bak`） | 续局与异常退出恢复 | 否 |
| 最佳纪录与最近对局 | `files/spatialpuzzle/puzzle-records.json` | 图库/战绩窗口展示按图片、按难度的最佳用时与步数 | 否 |
| 你的偏好（语言、主题、字号、音效/触觉开关、齿边等） | SharedPreferences `spatialpuzzle_settings` | 即时应用你的设置 | 否 |
| 切片位图缓存 | `files/spatialpuzzle/cache/` | 加快重开；可随时清除 | 否 |
| 完成图（仅当你主动点“保存完成图”） | 系统相册 `Pictures/SpatialPuzzle/`（MediaStore） | 你主动导出的完成图片 | 写入系统媒体库，由系统相册管理 |

内置图片库随 APK 分发（原创或 CC0-1.0），不涉及你的个人数据。

## 3. 权限逐项说明

| 权限 / 能力 | 是否声明 | 说明 |
| --- | --- | --- |
| `android.permission.INTERNET` | 否 | 应用完全离线，合并 Manifest 中不存在该权限。 |
| 存储全量权限（`READ/WRITE_EXTERNAL_STORAGE` 等） | 否 | 照片经 Photo Picker / SAF 授权访问；完成图经 MediaStore 写入，均无需存储权限。 |
| 相机 `CAMERA`、麦克风 `RECORD_AUDIO` | 否 | 不拍照、不录音；图片只来自系统选择器/文件/分享。 |
| 眼动 / 手部关节追踪权限 | 否 | 面板交互走系统眼动 hover + 捏合与手柄/键盘输入链，不读取眼动或手部关节数据。 |
| `com.picovr.permission.SPATIAL_DATA` | 面板切片否；MR 房间模式包将在进入 MR 模式时**运行时申请** | 仅用于识别真实桌面/墙面平面与头姿以锚定 MR 棋盘；拒绝后 MR 入口给出说明并回退完整可用的面板模式。本政策随 MR 包发布时更新。 |
| `<uses-feature android:name="android.hardware.vr.headtracking" required="false"/>` | 是（非权限） | 声明可在 PICO 头显运行；普通 Android 设备也可安装用于面板测试。 |

应用设置 `android:allowBackup="false"`，数据不进入系统云备份。

## 4. 第三方共享与 SDK

- 本应用**不向任何第三方共享、出售或上传你的数据**。
- 构建依赖的 PICO Spatial SDK（`com.pico.spatial:*:6.3.4`，PICO 开发者平台协议下的
  专有 SDK）与 AndroidX / Kotlin 是平台与基础库，在你的设备上由系统与应用进程本地
  使用；本应用不通过它们发送你的个人内容。PICO 平台自身的系统服务行为遵循 PICO
  隐私政策。
- 字体 Noto Sans SC（SIL OFL 1.1）与内置 CC0 素材为随包资源，不涉及数据收集。

## 5. 你的查询、删除与撤回途径

- **应用内清除**：设置 → 数据与隐私 →「清除全部数据」（确认后逐文件删除
  `spatialpuzzle/` 下的存档、战绩、用户图片索引与导入图，保留设置）。
- **系统层面**：在系统设置中卸载本应用，将删除应用私有目录内的全部数据；
  已主动保存到系统相册 `Pictures/SpatialPuzzle/` 的完成图需在系统相册中自行删除。
- **权限撤回**：面板模式不申请运行时权限；未来 MR 模式的空间数据权限可在系统设置
  中随时撤回，撤回后面板模式功能不受影响。
- 如对本政策或数据处理有疑问，请在 GitHub 仓库 Issues
  https://github.com/Boulea7/spatialpuzzle-xr/issues 中反馈（提交时请勿附带个人敏感信息）。

## 6. 政策更新

本政策可能随功能包（例如 MR 房间模式引入 `SPATIAL_DATA` 运行时权限）更新；
更新后会在仓库与商店页面公布新版本与生效日期。
