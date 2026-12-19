# SpatialPuzzle 空间拼图

简体中文 · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

在 **PICO Space Pro · PICO OS 6** 上，把自己的照片或 14 张内置插画拼回原样。拼图桌和图库能并排打开，离线即可玩，无需账号。界面支持简体中文和英语。

![Roborazzi 渲染的中文拼图桌](store/screens/real-desk-zh.png)

## 先拼一张 3×3

1. 启动「空间拼图」，完成或跳过引导。打开右上角「图库」，选一张插画，选择 **3×3**，点击「开始拼图」。还可以选 4×4 或 5×5。
2. 凝视碎片并捏合拖动，或用手柄射线指向碎片，按住扳机拖动。在距格子中心 0.42 格以内松手，碎片会吸附。**只有放对才锁定**，相邻碎片不会自动合并。
3. 试着把一片放错再撤销。已锁定的碎片无法撤销。暂停时计时停止，可从存档继续。全部锁定后，在图库查看每张图、每档难度的最佳用时和最少步数。

用 `Tab` 聚焦棋盘，方向键选择碎片或目标格，`Enter` 或空格第一次抓起、第二次放下。

| 对局 | 辅助 | 窗口 |
| --- | --- | --- |
| `P` 暂停或继续 · `R` 重开 | `H` 提示 3 秒 · `U` 撤销（最多 50 步） · `T` 切换四档参考图透明度 | `G` 图库 · `Esc` 逐层返回 |

齿轮菜单可切换语言、主题、字号、减少动效、音效及触觉反馈。用系统照片选择器、文件选择器、系统分享或 GazeDrop 文件夹导入时，副本保存在应用私有目录。完成后主动保存整图才会导出到 `Pictures/SpatialPuzzle`。面板版不请求联网权限，详见[隐私说明](PRIVACY.md)。

## 构建和验证

准备 JDK 21、Android SDK Platform 35 和 Build-Tools 35.0.0，设置 `ANDROID_HOME`。首次构建需要下载依赖，缓存齐全后可加 `--offline`。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

从仓库根目录运行以上命令。成功后在 `app/build/outputs/apk/debug/app-debug.apk` 取测试包。Release 默认未签名，本地头显测试可为 `assembleRelease` 加 `-Pvibelab.localDebugSigning=true`。仅支持 `arm64-v8a`，最低 API 32。

**当前版本仅支持面板玩法。** MR 已有 Kotlin 平面选择、坐标换算和跟踪恢复逻辑，尚不能把棋盘放到真实桌面或墙上。上图为 Compose 渲染。请在头显上另测双窗位置、捏合、手柄、音效和触觉，并按下方清单完成 30 分钟测试。

代码、工具、14 张插画与合成完成音采用 [MIT](LICENSE)。8 条 Kenney CC0 音效见[素材来源](ASSET_CREDITS.md)，几何代码与 SDK 见[第三方声明](THIRD_PARTY_NOTICES.md)。

[功能规格](docs/SPEC.md) · [开发参考](docs/DEVELOPMENT.md) · [真机测试清单](docs/SOAK_CHECKLIST.md) · [演示脚本](docs/ROADSHOW.md) · [参与贡献](CONTRIBUTING.md)
