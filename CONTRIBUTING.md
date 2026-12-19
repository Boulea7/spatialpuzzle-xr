# 参与 SpatialPuzzle 开发

先看[当前功能规格](docs/SPEC.md)和[开发参考](docs/DEVELOPMENT.md)。[调研稿](docs/CLONE_SPEC.md)含尚未实现的设计，尤其是 MR 房间模式。

## 按改动选择入口

在 [Kotlin 源码](app/src/main/kotlin/io/github/boulea7/spatialpuzzle) 中，跟随一次放置操作从 `ui/` 进入 `app/PuzzleController.kt`，再看 `domain/puzzle/PuzzleEngine.kt` 和 `SnapMath.kt`。存档与导入在 `data/`，选择器和导出在 `platform/`。在[测试树](app/src/test/kotlin/io/github/boulea7/spatialpuzzle)的对应包补回归测试。

- 改吸附逻辑时覆盖 0.42 格边界、错位不锁定和已锁定碎片不可撤销。改存档时验证主文件损坏后能从备份恢复。
- 改界面时核对凝视、手柄和键盘路径。需要更新商店截图时运行 `./gradlew :app:recordStoreScreens`，逐张检查 `store/screens/` 的差异。
- 改素材时同步[来源记录](ASSET_CREDITS.md)和[第三方声明](THIRD_PARTY_NOTICES.md)，保留 [MIT 许可](LICENSE)。涉及导入或导出时核对[隐私说明](PRIVACY.md)。

## 验证与 PR

配置 JDK 21、Android SDK Platform 35、Build-Tools 35.0.0 和 `ANDROID_HOME`。从根目录对照 [CI](.github/workflows/ci.yml) 运行相关检查。以下使用 Node.js 22 和 Python 3.12，CI 还会给许可检查加上 `--online`。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .
python3 -I -m unittest discover -s tools
python3 -I tools/build_gallery.py --check
bash scripts/check-ip-gate.sh
bash scripts/zero-leak-audit.sh
bash scripts/verify-licenses.sh
python3 -I tools/vibelab_check.py . --apk app/build/outputs/apk/release/app-release-unsigned.apk
```

PR 请写明复现步骤、预期和实际表现、运行过的检查及未测项。涉及洗牌时附上种子和难度。区分 JVM 模拟、Compose 渲染和[头显实测](docs/SOAK_CHECKLIST.md)，截图使用内置插画，避免暴露私人照片。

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
