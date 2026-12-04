package io.github.boulea7.spatialpuzzle.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.boulea7.spatialpuzzle.app.LocaleTag
import io.github.boulea7.spatialpuzzle.app.PuzzleSettings
import io.github.boulea7.spatialpuzzle.app.SelectedImage
import io.github.boulea7.spatialpuzzle.data.GalleryManifestParser
import io.github.boulea7.spatialpuzzle.data.GalleryAssetPaths
import io.github.boulea7.spatialpuzzle.i18n.PuzzleStringsBank
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTokens
import io.github.boulea7.spatialpuzzle.tokens.PuzzleTheme
import io.github.boulea7.spatialpuzzle.ui.GalleryWindowContent
import io.github.boulea7.spatialpuzzle.ui.OnboardingOverlay
import io.github.boulea7.spatialpuzzle.ui.SettingsContent
import io.github.boulea7.spatialpuzzle.ui.StatusCapsuleContent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

/**
 * WP8 真实帧截图测试（Robolectric NATIVE 图形 + Roborazzi）：
 * - real-gallery-zh/en：真实 [GalleryWindowContent]（真实控制器三难度通关纪录 +
 *   两条用户图 + 确定性缩略源 + 14 条清单），760×880dp → 1520×1760；
 * - real-settings-zh：真实 [SettingsContent]（360dp 宽、1500dp 高完整滚动列，对局中状态）→ 720×3000；
 * - real-onboarding-zh：三步引导第 1 步，1280×860dp → 2560×1720；
 * - real-capsule-zh：[StatusCapsuleContent] 直接渲染，420×140dp → 840×280。
 *
 * 输出目录由 `store.screens.dir` 注入（普通 testDebugUnitTest →
 * app/build/store-screens；recordPuzzleScreens → store/screens）。
 */
@RunWith(RobolectricTestRunner::class)
class GalleryScreenshotTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    @Config(qualifiers = GALLERY_QUALIFIERS, application = Application::class)
    fun realGalleryChinese() {
        val bundle = PuzzleScreenshotFixtures.galleryBundle(tempFolder.root, LocaleTag.ZH_CN)
        val builtin = GalleryManifestParser.parse(GalleryAssetPaths.galleryJson().readText()).images
        capturePng(
            fileName = "real-gallery-zh.png",
            expectedWidthPx = GALLERY_WIDTH_PX,
            expectedHeightPx = GALLERY_HEIGHT_PX,
        ) {
            PuzzleTheme(settings = bundle.controller.uiState.value.settings) {
                GalleryWindowContent(
                    controller = bundle.controller,
                    thumbSource = FixtureGalleryThumbSource(),
                    builtinImages = builtin,
                    onClose = {},
                    onLaunchImport = { true },
                    enableBackHandler = false,
                    initialSelected = SelectedImage.Builtin(PuzzleScreenshotFixtures.FIRST_IMAGE_ID),
                )
            }
        }
    }

    @Test
    @Config(qualifiers = GALLERY_QUALIFIERS, application = Application::class)
    fun realGalleryEnglish() {
        val bundle = PuzzleScreenshotFixtures.galleryBundle(tempFolder.root, LocaleTag.EN_US)
        val builtin = GalleryManifestParser.parse(GalleryAssetPaths.galleryJson().readText()).images
        capturePng(
            fileName = "real-gallery-en.png",
            expectedWidthPx = GALLERY_WIDTH_PX,
            expectedHeightPx = GALLERY_HEIGHT_PX,
        ) {
            PuzzleTheme(settings = bundle.controller.uiState.value.settings) {
                GalleryWindowContent(
                    controller = bundle.controller,
                    thumbSource = FixtureGalleryThumbSource(),
                    builtinImages = builtin,
                    onClose = {},
                    onLaunchImport = { true },
                    enableBackHandler = false,
                    initialSelected = SelectedImage.Builtin(PuzzleScreenshotFixtures.FIRST_IMAGE_ID),
                )
            }
        }
    }

    @Test
    @Config(qualifiers = SETTINGS_QUALIFIERS, application = Application::class)
    fun realSettingsChinese() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.ZH_CN,
            lockedCount = 2,
            withHint = false,
        )
        capturePng(
            fileName = "real-settings-zh.png",
            expectedWidthPx = SETTINGS_WIDTH_PX,
            expectedHeightPx = SETTINGS_HEIGHT_PX,
        ) {
            PuzzleTheme(settings = bundle.controller.uiState.value.settings) {
                SettingsContent(
                    state = bundle.controller.uiState.value,
                    controller = bundle.controller,
                    onClose = {},
                    modifier = Modifier.width(SETTINGS_WIDTH_DP.dp),
                )
            }
        }
    }

    @Test
    @Config(qualifiers = DESK_QUALIFIERS, application = Application::class)
    fun realOnboardingChinese() {
        capturePng(
            fileName = "real-onboarding-zh.png",
            expectedWidthPx = DESK_WIDTH_PX,
            expectedHeightPx = DESK_HEIGHT_PX,
        ) {
            PuzzleTheme(settings = PuzzleSettings(locale = LocaleTag.ZH_CN)) {
                // 生产中引导层压在 W1 暖纸棋盘之上；单独渲染 Overlay 时 0.42 ink
                // scrim 背后是透明，垫一层 Paper 以复现真机的暖调遮罩并让 PNG 不透明。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PuzzleTokens.Paper),
                ) {
                    OnboardingOverlay(
                        strings = PuzzleStringsBank.ZH_CN,
                        onFinish = {},
                        initialPage = 0,
                    )
                }
            }
        }
    }

    @Test
    @Config(qualifiers = CAPSULE_QUALIFIERS, application = Application::class)
    fun realCapsuleChinese() {
        val bundle = PuzzleScreenshotFixtures.midGameBundle(
            tempRoot = tempFolder.root,
            locale = LocaleTag.ZH_CN,
            lockedCount = 3,
            withHint = false,
        )
        capturePng(
            fileName = "real-capsule-zh.png",
            expectedWidthPx = CAPSULE_WIDTH_PX,
            expectedHeightPx = CAPSULE_HEIGHT_PX,
            // 胶囊是 840×280 的小尺寸扁平玻璃条，PNG 高度可压缩，不套用全屏帧 20KB 下限。
            minBytes = 3_000,
        ) {
            PuzzleTheme(settings = bundle.controller.uiState.value.settings) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PuzzleTokens.Paper),
                    contentAlignment = Alignment.Center,
                ) {
                    StatusCapsuleContent(state = bundle.controller.uiState.value)
                }
            }
        }
    }

    private fun capturePng(
        fileName: String,
        expectedWidthPx: Int,
        expectedHeightPx: Int,
        minBytes: Long = 20_000L,
        content: @Composable () -> Unit,
    ) {
        val dir = File(System.getProperty("store.screens.dir") ?: "build/store-screens")
        dir.mkdirs()
        val out = File(dir, fileName)
        captureRoboImage(out.absolutePath) { content() }

        assertTrue("screenshot was not written: ${out.absolutePath}", out.exists())
        assertTrue("screenshot too small: ${out.absolutePath} (${out.length()} bytes)", out.length() > minBytes)
        val (width, height) = readPngDimensions(out)
        assertTrue("screenshot has no decodable dimensions: ${out.absolutePath}", width > 0 && height > 0)
        assertTrue(
            "unexpected size for $fileName: ${width}x$height, expected ${expectedWidthPx}x$expectedHeightPx " +
                "(dp x xhdpi density 2)",
            width == expectedWidthPx && height == expectedHeightPx,
        )
        println("WP8_SCREEN $fileName ${width}x$height ${out.length()}B -> ${out.absolutePath}")
    }

    /** Parses the PNG IHDR width/height (big-endian uint32 at bytes 16..23). */
    private fun readPngDimensions(png: File): Pair<Int, Int> {
        DataInputStream(FileInputStream(png)).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            check(signature.contentEquals(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
            )) {
                "not a PNG: ${png.absolutePath}"
            }
            input.readInt()
            val type = ByteArray(4)
            input.readFully(type)
            check(type.contentEquals("IHDR".toByteArray())) { "missing IHDR: ${png.absolutePath}" }
            val width = input.readInt()
            val height = input.readInt()
            return width to height
        }
    }

    private companion object {
        const val GALLERY_QUALIFIERS = "w760dp-h880dp-xhdpi"
        const val GALLERY_WIDTH_PX: Int = 760 * 2
        const val GALLERY_HEIGHT_PX: Int = 880 * 2

        const val SETTINGS_WIDTH_DP: Int = 360
        // The settings subwindow content (language/theme/scale/motion/feedback/
        // gameplay/legal/data) is taller than the default 860dp panel viewport and
        // scrolls on-device; the store evidence frame captures the FULL column at
        // 1500dp so no segmented row is half-cut at the bitmap edge.
        const val SETTINGS_QUALIFIERS = "w360dp-h1500dp-xhdpi"
        const val SETTINGS_WIDTH_PX: Int = 360 * 2
        const val SETTINGS_HEIGHT_PX: Int = 1500 * 2

        const val DESK_QUALIFIERS = "w1280dp-h860dp-xhdpi"
        const val DESK_WIDTH_PX: Int = 1280 * 2
        const val DESK_HEIGHT_PX: Int = 860 * 2

        const val CAPSULE_QUALIFIERS = "w420dp-h140dp-xhdpi"
        const val CAPSULE_WIDTH_PX: Int = 420 * 2
        const val CAPSULE_HEIGHT_PX: Int = 140 * 2
    }
}
