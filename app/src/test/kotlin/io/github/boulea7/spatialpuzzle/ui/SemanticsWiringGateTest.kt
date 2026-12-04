package io.github.boulea7.spatialpuzzle.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * WP7 语义 / 人体工学接线门禁（源码扫描，不依赖 Robolectric）：
 *
 * 任务契约要求「可点元素都有标签且使用 60dp 热区令牌」。本测试钉死：
 * 1. ui/ 下每个 `.clickable(` 调用都带 `Role.Button`（CE-010）；
 * 2. 每个 [PuzzleIconButton] 调用点都传 `contentDescription`（纯图标按钮
 *    没有可见文字，必须有无障碍名称）；
 * 3. 不存在「clickable 修饰链上直接写 <60.dp 数值尺寸」（SP-ERG-001；
 *    图标 22/26dp 等子尺寸位于按钮内部子节点，不在 clickable 链上）；
 * 4. 共享按钮组件的高度走 `PuzzleTokens.HitTargetMin`（60dp）；
 * 5. 关键接线存在：PuzzleSurface 接 pieceDesc 语义与 mapKey 路由；
 *    PuzzleDesk 接 dispatchBoardKeyEvent 根路由与 PuzzleSurface；
 *    CropScreen 的裁剪框/滑块带双语 a11y 标签。
 *
 * WP8 会在此扩展 switch stateDescription 与设置滑块标签断言。
 */
class SemanticsWiringGateTest {

    private val uiDir: File = resolveUiDir()

    private fun uiFile(name: String): File = File(uiDir, name)

    private fun allUiSources(): List<File> =
        uiDir.listFiles { f -> f.extension == "kt" }?.toList().orEmpty()

    @Test
    fun everyClickableDeclaresRoleButton() {
        val violations = mutableListOf<String>()
        allUiSources().forEach { file ->
            val source = file.readText()
            var index = source.indexOf(".clickable(")
            while (index >= 0) {
                val open = source.indexOf('(', index)
                val args = extractBalancedParens(source, open)
                if (args != null && !args.content.contains("Role.")) {
                    violations += "${file.name}:${lineOf(source, index)} clickable without Role"
                }
                index = source.indexOf(".clickable(", index + 1)
            }
        }
        assertTrue(
            "all clickable elements must declare Role.Button/Tab/...:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun everyIconButtonCallSiteHasContentDescription() {
        val violations = mutableListOf<String>()
        allUiSources().forEach { file ->
            val source = file.readText()
            val marker = "PuzzleIconButton("
            var index = source.indexOf(marker)
            while (index >= 0) {
                // 跳过组件自身的函数声明（`fun PuzzleIconButton(`）。
                val prefix = source.substring((index - 4).coerceAtLeast(0), index)
                val isDeclaration = source.startsWith("fun ", index - 4) || prefix.endsWith("fun ")
                if (!isDeclaration) {
                    val open = source.indexOf('(', index)
                    val args = extractBalancedParens(source, open)
                    if (args == null || !args.content.contains("contentDescription")) {
                        violations += "${file.name}:${lineOf(source, index)} PuzzleIconButton without contentDescription"
                    }
                }
                index = source.indexOf(marker, index + 1)
            }
        }
        assertTrue(
            "icon-only buttons need contentDescription:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun noClickableChainDeclaresSub60DpSize() {
        // 与 tools/spatial-lint SP-ERG-001 同一口径的两条链正则。
        val chainRegex = Regex(
            "Modifier[\\s\\S]{0,160}?\\.(?:size|height|width)\\s*\\(\\s*(\\d+(?:\\.\\d+)?)\\.dp\\s*\\)" +
                "[\\s\\S]{0,120}?\\.clickable\\b" +
                "|Modifier[\\s\\S]{0,120}?\\.clickable\\b[\\s\\S]{0,120}?" +
                "\\.(?:size|height|width)\\s*\\(\\s*(\\d+(?:\\.\\d+)?)\\.dp\\s*\\)",
        )
        val violations = mutableListOf<String>()
        allUiSources().forEach { file ->
            chainRegex.findAll(file.readText()).forEach { match ->
                val dp = (match.groupValues[1].ifBlank { match.groupValues[2] }).toFloat()
                if (dp in 1f..59.999f) {
                    violations += "${file.name}:${lineOf(file.readText(), match.range.first)} sub-60dp clickable size $dp"
                }
            }
        }
        assertTrue(
            "clickable hit targets must use the 60dp token, not numeric sub-60dp:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun sharedButtonComponentsUseHitTargetToken() {
        val icons = uiFile("PuzzleIcons.kt").readText()
        val dialogs = uiFile("ConfirmDialogs.kt").readText()
        assertTrue("PuzzleIconButton/PuzzleControlButton must use PuzzleTokens.HitTargetMin",
            icons.contains("PuzzleTokens.HitTargetMin"))
        assertTrue("DialogButton must use PuzzleTokens.HitTargetMin",
            dialogs.contains("PuzzleTokens.HitTargetMin"))
    }

    @Test
    fun deskWiringContractsArePresent() {
        val surface = uiFile("PuzzleSurface.kt").readText()
        val desk = uiFile("PuzzleDesk.kt").readText()
        val crop = uiFile("CropScreen.kt").readText()

        assertTrue("PuzzleSurface must wire pieceDesc semantics", surface.contains("strings.pieceDesc("))
        assertTrue("PuzzleSurface must route mapKey", surface.contains("mapKey("))
        assertTrue("PuzzleSurface must translate Android key codes", surface.contains("androidKeyToBoardKey("))
        assertTrue("PuzzleDesk must collect controller uiState", desk.contains("controller.uiState.collectAsState()"))
        assertTrue("PuzzleDesk must host PuzzleSurface", desk.contains("PuzzleSurface("))
        assertTrue("PuzzleDesk must dispatch root key events", desk.contains("dispatchBoardKeyEvent("))
        assertTrue("PuzzleDesk must wire pointer intents",
            desk.contains("controller.onPointerGrab(") &&
                desk.contains("controller.onDrag(") &&
                desk.contains("controller.onRelease(") &&
                desk.contains("PuzzleIntent.CancelDrag"))
        assertTrue("CropScreen must label the frame with cropFrameA11y",
            crop.contains("strings.cropFrameA11y"))
        assertTrue("CropScreen must label the slider with cropSliderA11y",
            crop.contains("contentDescription = strings.cropSliderA11y"))
        assertTrue("CropScreen must map geometry through CropGeometry",
            crop.contains("toSourcePixels(") && crop.contains("clampCrop("))
    }

    @Test
    fun wp8GallerySettingsCapsuleOnboardingWiringContractsArePresent() {
        val galleryWindow = uiFile("GalleryWindow.kt").readText()
        val galleryGrid = uiFile("GalleryGrid.kt").readText()
        val settings = uiFile("SettingsSubwindow.kt").readText()
        val legal = uiFile("LegalScreen.kt").readText()
        val capsule = uiFile("StatusCapsule.kt").readText()
        val onboarding = uiFile("OnboardingOverlay.kt").readText()
        val records = uiFile("RecordsView.kt").readText()
        val states = uiFile("States.kt").readText()
        val desk = uiFile("PuzzleDesk.kt").readText()

        // 新文件齐备。
        listOf(
            "GalleryWindow.kt", "GalleryGrid.kt", "GallerySelectionController.kt",
            "SettingsSubwindow.kt", "LegalScreen.kt", "StatusCapsule.kt",
            "OnboardingOverlay.kt", "RecordsView.kt", "States.kt",
        ).forEach { name ->
            assertTrue("WP8 ui file must exist: $name", uiFile(name).isFile)
        }

        // 图库窗：真实内容入口、返回优先级、选择器桥、错误横幅与确认卡。
        assertTrue("GalleryWindow must expose GalleryWindowContent",
            galleryWindow.contains("fun GalleryWindowContent("))
        assertTrue("GalleryWindow must register BackHandler", galleryWindow.contains("BackHandler {"))
        assertTrue("GalleryWindow must wire PuzzlePickerBridge consumers",
            galleryWindow.contains("pickerBridge") && galleryWindow.contains("onPhotoPicked"))
        assertTrue("GalleryWindow must render ErrorBanner for import failures",
            galleryWindow.contains("ErrorBanner("))
        assertTrue("GalleryWindow must use NewGameConfirmDialog",
            galleryWindow.contains("NewGameConfirmDialog("))
        assertTrue("GalleryWindow must use ConfirmActionDialog for delete",
            galleryWindow.contains("ConfirmActionDialog("))
        assertTrue("GalleryGrid must use LazyVerticalGrid",
            galleryGrid.contains("LazyVerticalGrid("))
        assertTrue("GalleryGrid must depend on GalleryThumbSource seam",
            galleryGrid.contains("interface GalleryThumbSource") &&
                galleryGrid.contains("class RepositoryGalleryThumbSource"))
        assertTrue("GalleryGrid card must use Role.Button clickable",
            galleryGrid.contains("clickable(role = Role.Button"))

        // 设置：开关暴露 stateDescription + Role.Switch；音量滑块带 a11y 标签；
        // 分段控件与清除数据危险钮、Legal 入口齐全。
        assertTrue("Settings switch must declare Role.Switch",
            settings.contains("role = Role.Switch"))
        assertTrue("Settings switch must expose stateDescription (on/off)",
            settings.contains("stateDescription = if (checked) stateOn else stateOff"))
        assertTrue("Volume PuzzleSlider must carry settingsVolume contentDescription",
            settings.contains("contentDescription = strings.settingsVolume"))
        assertTrue("Settings must host language/theme/text/edge/opacity segments",
            settings.contains("ChoiceSegmented(") &&
                settings.contains("strings.languageNameZh") &&
                settings.contains("PuzzleSettings.GHOST_OPACITY_STEPS"))
        assertTrue("Settings clear-data must use danger DialogButton + confirm dialog",
            settings.contains("danger = true") &&
                settings.contains("ConfirmActionDialog(") &&
                settings.contains("controller.requestClearAllData()"))
        assertTrue("Settings must host Spatial Subwindow Right",
            settings.contains("Subwindow(") &&
                settings.contains("SubwindowPlacement.Right") &&
                settings.contains("Modifier.width(PuzzleTokens.SettingsSubwindowWidth)"))
        assertTrue("LegalScreen must read bundled assets, not WebView",
            legal.contains("assets.open(doc.assetPath)") &&
                !legal.contains("android.webkit.WebView") && !legal.contains("WebView("))
        assertTrue("Legal docs must cover privacy/license/credits/third_party",
            legal.contains("legal/privacy.md") && legal.contains("legal/mit.txt") &&
                legal.contains("legal/credits.md") && legal.contains("legal/third_party.md"))

        // 胶囊纯内容与文本契约。
        assertTrue("StatusCapsule must expose StatusCapsuleContent",
            capsule.contains("fun StatusCapsuleContent("))
        assertTrue("Capsule text must include n/N and mm:ss",
            capsule.contains("fun capsuleText(") && capsule.contains("formatMmSs("))

        // 引导三步与完成回调。
        assertTrue("Onboarding must have three steps",
            onboarding.contains("STEP_COUNT: Int = 3") &&
                onboarding.contains("strings.onboardingTitle1") &&
                onboarding.contains("strings.onboardingTitle3"))
        assertTrue("Onboarding finish must call onFinish",
            onboarding.contains("onFinish()"))

        // 战绩与空错态。
        assertTrue("RecordsView must render best + recent",
            records.contains("RecordsView(") && records.contains("snapshot.best") &&
                records.contains("snapshot.recent"))
        assertTrue("States must provide EmptyState and ErrorBanner",
            states.contains("fun EmptyState(") && states.contains("fun ErrorBanner("))

        // PuzzleDesk 总装 WP8 组件且保留 spatialChrome 测试接缝。
        assertTrue("PuzzleDesk must have spatialChrome seam",
            desk.contains("spatialChrome: Boolean = true"))
        assertTrue("PuzzleDesk must host OnboardingOverlay",
            desk.contains("OnboardingOverlay("))
        assertTrue("PuzzleDesk must host SettingsSubwindow",
            desk.contains("SettingsSubwindow("))
        assertTrue("PuzzleDesk must host Augment capsule",
            desk.contains("Augment(") && desk.contains("StatusCapsuleContent(state = s)"))
        assertTrue("PuzzleDesk must register BackHandler under spatialChrome",
            desk.contains("if (spatialChrome)") && desk.contains("BackHandler {"))
    }

    private fun extractBalancedParens(source: String, openIdx: Int): Match? {
        if (openIdx < 0 || source[openIdx] != '(') return null
        var depth = 0
        for (i in openIdx until source.length) {
            when (source[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return Match(source.substring(openIdx + 1, i))
                }
            }
        }
        return null
    }

    private data class Match(val content: String)

    private fun lineOf(source: String, index: Int): Int =
        source.substring(0, index).count { it == '\n' } + 1

    private fun resolveUiDir(): File {
        val candidates = mutableListOf<File>()
        var dir = File(System.getProperty("user.dir") ?: ".")
        repeat(6) {
            candidates += File(dir, "app/src/main/kotlin/io/github/boulea7/spatialpuzzle/ui")
            candidates += File(dir, "src/main/kotlin/io/github/boulea7/spatialpuzzle/ui")
            dir = dir.parentFile ?: return@repeat
        }
        return candidates.firstOrNull { it.isDirectory }
            ?: error("cannot locate ui source dir from user.dir=${System.getProperty("user.dir")}; tried $candidates")
    }
}
